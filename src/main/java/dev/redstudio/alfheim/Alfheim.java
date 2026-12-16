package dev.redstudio.alfheim;

import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.connect.IMixinConnector;
import org.spongepowered.asm.mixin.transformer.Config;
import zone.rong.mixinbooter.service.ModDiscoverer;

import static dev.redstudio.alfheim.ProjectConstants.*;

//    /$$$$$$  /$$  /$$$$$$  /$$                 /$$
//   /$$__  $$| $$ /$$__  $$| $$                |__/
//  | $$  \ $$| $$| $$  \__/| $$$$$$$   /$$$$$$  /$$ /$$$$$$/$$$$
//  | $$$$$$$$| $$| $$$$    | $$__  $$ /$$__  $$| $$| $$_  $$_  $$
//  | $$__  $$| $$| $$_/    | $$  \ $$| $$$$$$$$| $$| $$ \ $$ \ $$
//  | $$  | $$| $$| $$      | $$  | $$| $$_____/| $$| $$ | $$ | $$
//  | $$  | $$| $$| $$      | $$  | $$|  $$$$$$$| $$| $$ | $$ | $$
//  |__/  |__/|__/|__/      |__/  |__/ \_______/|__/|__/ |__/ |__/
/// The main class of Alfheim. 
///
/// This class contains constants and metadata & declares the mixins configs.
///
/// Sampo: no longer a `@Mod`, the `sampo` mod container stands in for it. It is still the jar's `MixinConnector`.
///
/// @author Luna Mira Lage (Desoroxxx)
/// @since 1.0
public final class Alfheim implements IMixinConnector {

	// TODO: Separate bugfixes and lighting engine

	/// `2 light types * 4 directions * 2 halves * (inwards + outwards)`
	public static final byte FLAG_COUNT = 32;

    public static final boolean IS_DYNAMIC_LIGHTS_LOADED = ModDiscoverer.isModPresent("dynamiclights");
	public static final boolean IS_FLUIDLOGGED_API_LOADED = ModDiscoverer.isModPresent("fluidlogged_api");
	public static final boolean IS_NOTHIRIUM_LOADED = ModDiscoverer.isModPresent("nothirium");
	public static final boolean IS_VINTAGIUM_LOADED = ModDiscoverer.isModPresent("vintagium");
	// Sampo: Embeddium Legacy is a Celeritas fork and schedules chunk rebuilds the same way
	public static final boolean IS_CELERITAS_LOADED = ModDiscoverer.isModPresent("celeritas") || ModDiscoverer.isModPresent("embeddiumlegacy");

	/// Checks if Cubic Chunks is installed.
	///
	/// @return `true` if Cubic Chunks is installed, `false` otherwise
	public static boolean isCubicChunksInstalled() {
		try {
			Class.forName("io.github.opencubicchunks.cubicchunks.core.asm.CubicChunksCoreContainer");
		} catch (final ClassNotFoundException ignored) {
			return false;
		}

		return true;
	}

	@Override
	public void connect() {
		// We first do our check for Phosphor/Hesperus because if we disable them and CC is installed we will prevent a crash ^^
		if (ModDiscoverer.isModPresent("phosphor-lighting")) {
			LOGGER.warn("Phosphor/Hesperus was detected, {} replaces them entirely, will now attempt blacklisting their mixins. You should remove Phosphor/Hesperus", NAME);
			Config.blacklist("mixins.phosphor.json");
		}

		if (isCubicChunksInstalled()) {
			LOGGER.warn("Cubic Chunks was detected, it uses it's own lighting engine, {} will not load", NAME);
		} else {
			Mixins.addConfiguration("mixins." + ID + ".json");
		}
	}
}
