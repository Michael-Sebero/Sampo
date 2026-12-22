package com.michaelsebero.sampo.client.light;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/// Spreads colored light through the client world.
///
/// The rules mirror vanilla block light so the two stay in step: a source of level 15 reaches 14 blocks, every block
/// passed costs at least one level (more for blocks with light opacity, such as water), and fully opaque blocks stop
/// it. The difference is that red, green and blue are spread separately, so a red lamp next to a blue one lights the
/// space between them purple. Filters (stained glass) limit each channel of light passing through them, see
/// [LightColor#filter(int, int)].
///
/// Only the hue of this light reaches the screen; how bright a block is still comes from vanilla (or Alfheim's)
/// light levels, smooth lighting and ambient occlusion, see [com.michaelsebero.sampo.client.light.render].
///
/// Client thread only. A placed or broken block is relit immediately; filling in a newly loaded chunk is spread over
/// frames by [#tick(long)].
public final class ColoredLightEngine {

	private static final int[] OFFSET_X = {1, -1, 0, 0, 0, 0};
	private static final int[] OFFSET_Y = {0, 0, 1, -1, 0, 0};
	private static final int[] OFFSET_Z = {0, 0, 0, 0, 1, -1};

	/// How long dirty sections may wait while chunks are still filling in, so one chunk is not re-meshed every frame.
	private static final long FLUSH_INTERVAL_NANOS = 100_000_000L;

	/// Whether a block class overrides Forge's `Block#getLightValue(IBlockState, IBlockAccess, BlockPos)`. Forge added
	/// that method, so it has the same name in and out of the development environment.
	private static final ClassValue<Boolean> COMPUTES_LIGHT = new ClassValue<Boolean>() {
		@Override
		protected Boolean computeValue(final Class<?> type) {
			try {
				return type.getMethod("getLightValue", IBlockState.class, IBlockAccess.class, BlockPos.class).getDeclaringClass() != Block.class;
			} catch (final NoSuchMethodException | LinkageError exception) {
				return true; // cannot tell, so ask the block every time
			}
		}
	};

	private final WorldClient world;
	private final EmitterColors colors;
	private final ColoredLightStorage storage = new ColoredLightStorage();

	private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

	/// Relighting caused by block changes, drained every frame regardless of the budget.
	private final LongArrayFIFOQueue priorityQueue = new LongArrayFIFOQueue();
	/// Relighting caused by chunks loading, drained within the frame budget.
	private final LongArrayFIFOQueue backgroundQueue = new LongArrayFIFOQueue();

	private final LongArrayFIFOQueue decreasePositions = new LongArrayFIFOQueue();
	private final IntArrayFIFOQueue decreaseValues = new IntArrayFIFOQueue();

	private final LongLinkedOpenHashSet pendingChunks = new LongLinkedOpenHashSet();
	private final LongOpenHashSet dirtySections = new LongOpenHashSet();

	private boolean urgentFlush;
	private long lastFlush;

	public ColoredLightEngine(final WorldClient world, final EmitterColors colors) {
		this.world = world;
		this.colors = colors;
	}

	public WorldClient world() {
		return world;
	}

	public ColoredLightStorage storage() {
		return storage;
	}

	// ----- world events -------------------------------------------------------------------------------------------

	public void onChunkLoaded(final int chunkX, final int chunkZ) {
		storage.addColumn(chunkX, chunkZ);
		pendingChunks.add(ChunkPos.asLong(chunkX, chunkZ));
	}

	public void onChunkUnloaded(final int chunkX, final int chunkZ) {
		storage.removeColumn(chunkX, chunkZ);
		pendingChunks.remove(ChunkPos.asLong(chunkX, chunkZ));
	}

	/// A block changed: remove the light it may have been carrying or emitting, then let it emit and let light from
	/// around it flow back in.
	public void onBlockChanged(final int x, final int y, final int z) {
		if (y < 0 || y > 255 || storage.column(x >> 4, z >> 4) == null)
			return;

		final int old = storage.get(x, y, z);

		if (old != 0) {
			write(x, y, z, 0);
			decreasePositions.enqueue(pack(x, y, z));
			decreaseValues.enqueue(old);
			runDecrease();
		}

		final int emission = emissionAt(x, y, z);

		if (emission != 0)
			seed(x, y, z, emission, priorityQueue);

		for (int direction = 0; direction < 6; direction++) {
			final int nx = x + OFFSET_X[direction];
			final int ny = y + OFFSET_Y[direction];
			final int nz = z + OFFSET_Z[direction];

			if (storage.get(nx, ny, nz) != 0)
				priorityQueue.enqueue(pack(nx, ny, nz));
		}

		urgentFlush = true;
	}

	/// Forgets every color so it is worked out again (after a config or resource change).
	public void relightAll() {
		storage.clear();
		priorityQueue.clear();
		backgroundQueue.clear();
		pendingChunks.clear();

		final Minecraft minecraft = Minecraft.getMinecraft();

		if (minecraft.player == null)
			return;

		final int centerX = (int) Math.floor(minecraft.player.posX) >> 4;
		final int centerZ = (int) Math.floor(minecraft.player.posZ) >> 4;
		final int radius = minecraft.gameSettings.renderDistanceChunks + 1;

		for (int chunkX = centerX - radius; chunkX <= centerX + radius; chunkX++)
			for (int chunkZ = centerZ - radius; chunkZ <= centerZ + radius; chunkZ++)
				if (world.getChunkProvider().getLoadedChunk(chunkX, chunkZ) != null)
					onChunkLoaded(chunkX, chunkZ);
	}

	// ----- per frame ----------------------------------------------------------------------------------------------

	/// Does block-change relighting in full, then chunk fill-in until `budgetNanos` is spent, then asks Embeddium
	/// Legacy to re-mesh what changed.
	public void tick(final long budgetNanos) {
		final long start = System.nanoTime();
		final long deadline = start + budgetNanos;

		drain(priorityQueue, Long.MAX_VALUE);

		while (System.nanoTime() < deadline) {
			if (!backgroundQueue.isEmpty()) {
				drain(backgroundQueue, deadline);
			} else if (!pendingChunks.isEmpty()) {
				final long chunk = pendingChunks.removeFirstLong();
				fillChunk((int) chunk, (int) (chunk >>> 32));
			} else {
				break;
			}
		}

		final boolean idle = backgroundQueue.isEmpty() && pendingChunks.isEmpty();

		if (!dirtySections.isEmpty() && (urgentFlush || idle || start - lastFlush > FLUSH_INTERVAL_NANOS)) {
			flushDirtySections();
			lastFlush = start;
			urgentFlush = false;
		}
	}

	private void drain(final LongArrayFIFOQueue queue, final long deadline) {
		int sinceClockCheck = 0;

		while (!queue.isEmpty()) {
			spreadFrom(queue.dequeueLong(), queue);

			if (++sinceClockCheck == 256) {
				sinceClockCheck = 0;

				if (System.nanoTime() >= deadline)
					return;
			}
		}
	}

	// ----- propagation --------------------------------------------------------------------------------------------

	/// Seeds every light source of a freshly loaded chunk, and pulls in light that already reached its edges from
	/// neighbours loaded earlier.
	private void fillChunk(final int chunkX, final int chunkZ) {
		final Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);

		if (chunk == null || chunk.isEmpty() || storage.column(chunkX, chunkZ) == null)
			return;

		final int baseX = chunkX << 4;
		final int baseZ = chunkZ << 4;

		for (final ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
			if (section == null || section.isEmpty() || isAllZero(section.getBlockLight()))
				continue;

			final int baseY = section.getYLocation();

			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						final IBlockState state = section.get(x, y, z);

						if (state.getLightValue() == 0 && !hasDynamicLight(state))
							continue;

						final int emission = emissionAt(baseX + x, baseY + y, baseZ + z);

						if (emission != 0)
							seed(baseX + x, baseY + y, baseZ + z, emission, backgroundQueue);
					}
				}
			}
		}

		pullFromNeighbour(chunkX - 1, chunkZ, 15, true, baseX - 1);
		pullFromNeighbour(chunkX + 1, chunkZ, 0, true, baseX + 16);
		pullFromNeighbour(chunkX, chunkZ - 1, 15, false, baseZ - 1);
		pullFromNeighbour(chunkX, chunkZ + 1, 0, false, baseZ + 16);
	}

	/// Forge lets blocks compute their light from the world, which [IBlockState#getLightValue()] cannot see. Some do so
	/// from a tile entity, others from no more than their state (modded glow berries, for example).
	private static boolean hasDynamicLight(final IBlockState state) {
		final Block block = state.getBlock();
		return COMPUTES_LIGHT.get(block.getClass()) || block.hasTileEntity(state);
	}

	private void pullFromNeighbour(final int chunkX, final int chunkZ, final int edge, final boolean alongX, final int worldEdge) {
		final ColoredLightStorage.Column column = storage.column(chunkX, chunkZ);

		if (column == null)
			return;

		for (int sectionY = 0; sectionY < 16; sectionY++) {
			final short[] section = column.sections[sectionY];

			if (section == null)
				continue;

			for (int y = 0; y < 16; y++) {
				for (int across = 0; across < 16; across++) {
					final int index = alongX ? ColoredLightStorage.index(edge, y, across) : ColoredLightStorage.index(across, y, edge);

					if (section[index] == 0)
						continue;

					final int worldY = sectionY << 4 | y;

					if (alongX)
						backgroundQueue.enqueue(pack(worldEdge, worldY, (chunkZ << 4) + across));
					else
						backgroundQueue.enqueue(pack((chunkX << 4) + across, worldY, worldEdge));
				}
			}
		}
	}

	private void seed(final int x, final int y, final int z, final int emission, final LongArrayFIFOQueue queue) {
		final int current = storage.get(x, y, z);
		final int combined = LightColor.max(current, emission);

		if (combined != current)
			write(x, y, z, combined);

		queue.enqueue(pack(x, y, z));
	}

	/// Spreads the light stored at one position to its six neighbours (the increase half of the algorithm).
	private void spreadFrom(final long packedPos, final LongArrayFIFOQueue queue) {
		final int x = unpackX(packedPos);
		final int y = unpackY(packedPos);
		final int z = unpackZ(packedPos);
		final int light = storage.get(x, y, z);

		if (light == 0)
			return;

		for (int direction = 0; direction < 6; direction++) {
			final int nx = x + OFFSET_X[direction];
			final int ny = y + OFFSET_Y[direction];
			final int nz = z + OFFSET_Z[direction];

			if (ny < 0 || ny > 255 || storage.column(nx >> 4, nz >> 4) == null)
				continue;

			final IBlockState state = world.getBlockState(mutablePos.setPos(nx, ny, nz));
			final int cost = Math.max(1, state.getLightOpacity(world, mutablePos));

			if (cost >= 15)
				continue;

			int candidate = LightColor.attenuate(light, cost);

			if (candidate == 0)
				continue;

			final int filter = colors.filterColor(state);

			if (filter != -1) {
				candidate = LightColor.filter(candidate, filter);

				if (candidate == 0)
					continue;
			}

			final int current = storage.get(nx, ny, nz);
			final int combined = LightColor.max(current, candidate);

			if (combined != current) {
				write(nx, ny, nz, combined);
				queue.enqueue(pack(nx, ny, nz));
			}
		}
	}

	/// Removes light that came from positions already cleared (the decrease half). Any neighbour that is at least as
	/// bright in a channel got that light from elsewhere and is queued to fill the hole back in; light sources that
	/// get cleared are re-seeded.
	private void runDecrease() {
		while (!decreasePositions.isEmpty()) {
			final long packedPos = decreasePositions.dequeueLong();
			final int removed = decreaseValues.dequeueInt();
			final int x = unpackX(packedPos);
			final int y = unpackY(packedPos);
			final int z = unpackZ(packedPos);

			for (int direction = 0; direction < 6; direction++) {
				final int nx = x + OFFSET_X[direction];
				final int ny = y + OFFSET_Y[direction];
				final int nz = z + OFFSET_Z[direction];
				final int neighbour = storage.get(nx, ny, nz);

				if (neighbour == 0)
					continue;

				int clear = 0;
				int keep = 0;

				for (int shift = 0; shift <= 8; shift += 4) {
					final int channel = neighbour >>> shift & 0xF;
					final int removedChannel = removed >>> shift & 0xF;

					if (channel != 0 && channel < removedChannel)
						clear |= channel << shift;
					else
						keep |= channel << shift;
				}

				if (clear == 0) {
					// Brighter than what was removed: a light path that survives, use it to relight
					priorityQueue.enqueue(pack(nx, ny, nz));
					continue;
				}

				final int emission = emissionAt(nx, ny, nz);
				final int remaining = emission != 0 ? LightColor.max(keep, emission) : keep;

				write(nx, ny, nz, remaining);
				decreasePositions.enqueue(pack(nx, ny, nz));
				decreaseValues.enqueue(clear);

				if (remaining != 0)
					priorityQueue.enqueue(pack(nx, ny, nz));
			}
		}
	}

	private int emissionAt(final int x, final int y, final int z) {
		final IBlockState state = world.getBlockState(mutablePos.setPos(x, y, z));

		// Modded blocks compute these from the world and occasionally throw; such a block just stays uncolored
		try {
			final int level = state.getLightValue(world, mutablePos);

			if (level <= 0)
				return 0;

			return LightColor.emission(Math.min(level, 15), colors.emitterColor(state.getActualState(world, mutablePos)));
		} catch (final RuntimeException exception) {
			return 0;
		}
	}

	private void write(final int x, final int y, final int z, final int packed) {
		if (storage.set(x, y, z, packed))
			markDirty(x, y, z);
	}

	// ----- re-meshing ---------------------------------------------------------------------------------------------

	/// Vertices on a section's faces read light from the neighbouring section too, so a change on a section's edge
	/// dirties the section across that edge as well.
	private void markDirty(final int x, final int y, final int z) {
		final int sectionX = x >> 4;
		final int sectionY = y >> 4;
		final int sectionZ = z >> 4;

		dirtySections.add(pack(sectionX, sectionY, sectionZ));

		final int localX = x & 15;
		final int localY = y & 15;
		final int localZ = z & 15;

		if (localX == 0)
			dirtySections.add(pack(sectionX - 1, sectionY, sectionZ));
		else if (localX == 15)
			dirtySections.add(pack(sectionX + 1, sectionY, sectionZ));

		if (localY == 0 && sectionY > 0)
			dirtySections.add(pack(sectionX, sectionY - 1, sectionZ));
		else if (localY == 15 && sectionY < 15)
			dirtySections.add(pack(sectionX, sectionY + 1, sectionZ));

		if (localZ == 0)
			dirtySections.add(pack(sectionX, sectionY, sectionZ - 1));
		else if (localZ == 15)
			dirtySections.add(pack(sectionX, sectionY, sectionZ + 1));
	}

	private void flushDirtySections() {
		final RenderGlobal renderGlobal = Minecraft.getMinecraft().renderGlobal;

		if (renderGlobal == null) {
			dirtySections.clear();
			return;
		}

		for (final LongIterator iterator = dirtySections.iterator(); iterator.hasNext(); ) {
			final long section = iterator.nextLong();
			final int minX = unpackX(section) << 4;
			final int minY = unpackY(section) << 4;
			final int minZ = unpackZ(section) << 4;

			// RenderGlobal widens the range by one block on every side, so this asks for exactly one section
			renderGlobal.markBlockRangeForRenderUpdate(minX + 1, minY + 1, minZ + 1, minX + 14, minY + 14, minZ + 14);
		}

		dirtySections.clear();
	}

	private static boolean isAllZero(final NibbleArray nibbles) {
		for (final byte value : nibbles.getData())
			if (value != 0)
				return false;

		return true;
	}

	// ----- positions ----------------------------------------------------------------------------------------------

	// Same layout as BlockPos#toLong: 26 bits x, 12 bits y, 26 bits z

	static long pack(final int x, final int y, final int z) {
		return ((long) x & 0x3FFFFFFL) << 38 | ((long) y & 0xFFFL) << 26 | (long) z & 0x3FFFFFFL;
	}

	static int unpackX(final long packed) {
		return (int) (packed >> 38);
	}

	static int unpackY(final long packed) {
		return (int) (packed << 26 >> 52);
	}

	static int unpackZ(final long packed) {
		return (int) (packed << 38 >> 38);
	}
}
