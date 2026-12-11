package dev.redstudio.valkyrie.config;

import com.michaelsebero.sampo.SampoConstants;
import com.michaelsebero.sampo.config.EarlyConfig;
import dev.redstudio.valkyrie.Valkyrie;
import net.minecraft.init.Blocks;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.Display;

/// Sampo: lives in `config/sampo/valkyrie.cfg` and belongs to the `sampo` mod container. Upstream used ConfigAnytime
/// to read it before mods are constructed; Sampo reads the few values needed that early with [EarlyConfig] instead,
/// so ConfigAnytime is not a dependency. The cloud, fog and wireframe options were removed together with the features.
@Config(modid = SampoConstants.ID, name = SampoConstants.ID + "/valkyrie", category = "valkyrie")
public final class ValkyrieConfig {

	public static final GeneralConfig general = new GeneralConfig();

	public static final ZoomConfig zoom = new ZoomConfig();

	public static final GraphicsConfig graphics = new GraphicsConfig();

	public static final MC67532Fix mc67532Fix = new MC67532Fix();

	public static final class GeneralConfig {

		@Config.RequiresMcRestart
		public boolean highPrecisionDepthBuffer = false;
		public boolean customIcons = false;

		public String windowTitle = "Minecraft";
	}

	public static final class ZoomConfig {

		public boolean smoothZoom = true;
		public boolean smoothCamera = true;

		@Config.RangeDouble(min = 1, max = 10)
		public double zoomMultiplier = 3;
		@Config.RangeDouble(min = 1, max = 10)
		public double smoothZoomSpeed = 5;
	}

	public static final class GraphicsConfig {

		public final LeavesConfig leaves = new LeavesConfig();

		public static final class LeavesConfig {

			public boolean fancyLeaves = true;
			public boolean leavesCulling = true;

			@Config.RangeInt(min = 1, max = 127)
			public byte leavesCullingDepth = 4;
		}
	}

	public static final class MC67532Fix {

		@Config.RequiresMcRestart
		public boolean enabled = true;

		@Config.RangeInt(min = 3, max = 127)
		public byte offset = 3;
	}

	private static boolean synced = false;

	/// Called once Forge has loaded this config, after which [#loadEarly()] must not overwrite it.
	public static void markSynced() {
		synced = true;
	}

	/// Fills in the values that are needed before Forge loads configs (window creation and mixin selection).
	///
	/// Safe to call more than once and from the coremod; does nothing once Forge has synced the config.
	public static void loadEarly() {
		if (synced)
			return;

		final EarlyConfig early = EarlyConfig.open("valkyrie");

		general.highPrecisionDepthBuffer = early.getBoolean("highPrecisionDepthBuffer", general.highPrecisionDepthBuffer);
		general.customIcons = early.getBoolean("customIcons", general.customIcons);
		general.windowTitle = early.getString("windowTitle", general.windowTitle);
		mc67532Fix.enabled = early.getBoolean("enabled", mc67532Fix.enabled, "mc67532fix");
	}

	@Mod.EventBusSubscriber(modid = SampoConstants.ID, value = Side.CLIENT)
	public static final class EventHandler {

		@SubscribeEvent
		public static void onConfigChanged(final ConfigChangedEvent.OnConfigChangedEvent onConfigChangedEvent) {
			if (!onConfigChangedEvent.getModID().equals(SampoConstants.ID))
				return;

			ConfigManager.sync(SampoConstants.ID, Config.Type.INSTANCE);

			Display.setTitle(ValkyrieConfig.general.windowTitle);
			Valkyrie.MC.setWindowIcon();

			// The values do not matter as we inject code that fetches it from the config file
			Blocks.LEAVES.setGraphicsLevel(true);
			Blocks.LEAVES2.setGraphicsLevel(true);

			if (Valkyrie.MC.renderGlobal != null)
				Valkyrie.MC.renderGlobal.loadRenderers();
		}
	}
}
