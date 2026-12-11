package com.michaelsebero.sampo.client.light;

import com.michaelsebero.embeddiumlegacy.api.shader.ShaderModApi;
import com.michaelsebero.sampo.SampoConstants;
import com.michaelsebero.sampo.client.light.render.ColoredChunkVertexType;
import com.michaelsebero.sampo.client.light.render.ColoredTerrainPrograms;
import com.michaelsebero.sampo.config.ColoredLightingConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraftforge.client.resource.IResourceType;
import net.minecraftforge.client.resource.ISelectiveResourceReloadListener;
import net.minecraftforge.client.resource.VanillaResourceType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkMeshFormats;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/// Owns the [ColoredLightEngine] of the client world and connects it to Forge events and Embeddium Legacy.
///
/// Embeddium Legacy is asked to mesh terrain in [ColoredChunkVertexType] and to draw it with
/// [ColoredTerrainPrograms]; both step aside while a shader pack is active, since shader packs bring their own
/// terrain programs and vertex formats.
public final class ColoredLightManager {

	private static volatile @Nullable ColoredLightEngine engine;

	private static EmitterColors colors;

	private ColoredLightManager() {
	}

	/// The storage chunk builder threads read from, or null when there is no colored light.
	public static @Nullable ColoredLightStorage activeStorage() {
		final ColoredLightEngine current = engine;
		return current != null ? current.storage() : null;
	}

	public static void init() {
		colors = new EmitterColors();

		ShaderModApi.registerVertexTypes(ColoredLightManager::selectVertexType);
		ShaderModApi.registerTerrainPrograms(new ColoredTerrainPrograms());

		MinecraftForge.EVENT_BUS.register(ColoredLightManager.class);

		final IResourceManager resourceManager = Minecraft.getMinecraft().getResourceManager();

		if (resourceManager instanceof IReloadableResourceManager)
			((IReloadableResourceManager) resourceManager).registerReloadListener((ISelectiveResourceReloadListener) ColoredLightManager::onResourcesReloaded);
	}

	private static @Nullable ChunkVertexType selectVertexType(final ChunkVertexType defaultType) {
		if (!ColoredLightingConfig.enabled || ShaderModApi.isShaderPackActive())
			return null;

		if (defaultType != ChunkMeshFormats.COMPACT && defaultType != ChunkMeshFormats.VANILLA_LIKE)
			return null;

		if (!ColoredChunkVertexType.canWrap(defaultType))
			return null;

		return defaultType == ChunkMeshFormats.COMPACT ? COMPACT : VANILLA_LIKE;
	}

	private static final ColoredChunkVertexType COMPACT = new ColoredChunkVertexType(ChunkMeshFormats.COMPACT);
	private static final ColoredChunkVertexType VANILLA_LIKE = new ColoredChunkVertexType(ChunkMeshFormats.VANILLA_LIKE);

	// ----- lifecycle ----------------------------------------------------------------------------------------------

	@SubscribeEvent
	public static void onWorldLoad(final WorldEvent.Load event) {
		if (!(event.getWorld() instanceof WorldClient) || !ColoredLightingConfig.enabled)
			return;

		final WorldClient world = (WorldClient) event.getWorld();
		final ColoredLightEngine created = new ColoredLightEngine(world, colors);

		world.addEventListener(new BlockListener(created));
		engine = created;
	}

	@SubscribeEvent
	public static void onWorldUnload(final WorldEvent.Unload event) {
		final ColoredLightEngine current = engine;

		// The new world of a dimension change is loaded before the old one is unloaded
		if (current != null && current.world() == event.getWorld())
			engine = null;
	}

	/// Called from [com.michaelsebero.sampo.mixin.NetHandlerPlayClientMixin] once a chunk packet has been read into
	/// the world. Forge's chunk load event fires before the client has filled the chunk in.
	public static void onChunkData(final int chunkX, final int chunkZ) {
		final ColoredLightEngine current = engine;

		if (current != null)
			current.onChunkLoaded(chunkX, chunkZ);
	}

	@SubscribeEvent
	public static void onChunkUnload(final ChunkEvent.Unload event) {
		final ColoredLightEngine current = engine;

		if (current != null && event.getWorld().isRemote)
			current.onChunkUnloaded(event.getChunk().x, event.getChunk().z);
	}

	@SubscribeEvent
	public static void onRenderTick(final TickEvent.RenderTickEvent event) {
		final ColoredLightEngine current = engine;

		if (current == null || event.phase != TickEvent.Phase.START)
			return;

		try {
			current.tick((long) (ColoredLightingConfig.frameBudgetMillis * 1_000_000L));
		} catch (final RuntimeException exception) {
			// Never take the client down over colors: drop the engine, terrain keeps vanilla light
			engine = null;
			SampoConstants.LOGGER.error("Colored light failed and was turned off for this world", exception);
		}
	}

	@SubscribeEvent
	public static void onConfigChanged(final ConfigChangedEvent.OnConfigChangedEvent event) {
		if (!event.getModID().equals(SampoConstants.ID))
			return;

		ConfigManager.sync(SampoConstants.ID, Config.Type.INSTANCE);
		relight();
	}

	private static void onResourcesReloaded(final IResourceManager manager, final Predicate<IResourceType> types) {
		// Texture-sampled colors depend on the resource packs in use
		if (types.test(VanillaResourceType.TEXTURES) || types.test(VanillaResourceType.MODELS))
			relight();
	}

	private static void relight() {
		if (colors == null)
			return;

		colors.reload();

		final ColoredLightEngine current = engine;

		if (current != null)
			current.relightAll();
	}

	/// Forwards block changes in the client world to the engine.
	private static final class BlockListener implements IWorldEventListener {

		private final ColoredLightEngine owner;

		BlockListener(final ColoredLightEngine owner) {
			this.owner = owner;
		}

		@Override
		public void notifyBlockUpdate(final World world, final BlockPos pos, final IBlockState oldState, final IBlockState newState, final int flags) {
			// Tile entity syncs re-send the same state; nothing about the light changed
			if (oldState == newState || engine != owner)
				return;

			owner.onBlockChanged(pos.getX(), pos.getY(), pos.getZ());
		}

		@Override
		public void notifyLightSet(final BlockPos pos) {
		}

		@Override
		public void markBlockRangeForRenderUpdate(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
		}

		@Override
		public void playSoundToAllNearExcept(final @Nullable EntityPlayer player, final SoundEvent sound, final SoundCategory category, final double x, final double y, final double z, final float volume, final float pitch) {
		}

		@Override
		public void playRecord(final SoundEvent sound, final BlockPos pos) {
		}

		@Override
		public void spawnParticle(final int particleID, final boolean ignoreRange, final double xCoord, final double yCoord, final double zCoord, final double xSpeed, final double ySpeed, final double zSpeed, final int... parameters) {
		}

		@Override
		public void spawnParticle(final int id, final boolean ignoreRange, final boolean minimiseParticleLevel, final double x, final double y, final double z, final double xSpeed, final double ySpeed, final double zSpeed, final int... parameters) {
		}

		@Override
		public void onEntityAdded(final Entity entity) {
		}

		@Override
		public void onEntityRemoved(final Entity entity) {
		}

		@Override
		public void broadcastSound(final int soundID, final BlockPos pos, final int data) {
		}

		@Override
		public void playEvent(final EntityPlayer player, final int type, final BlockPos blockPos, final int data) {
		}

		@Override
		public void sendBlockBreakProgress(final int breakerId, final BlockPos pos, final int progress) {
		}
	}
}
