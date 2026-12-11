package com.michaelsebero.sampo;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import static com.michaelsebero.sampo.SampoConstants.*;

/// Sampo: Alfheim, Valkyrie and Red Core in one mod, with colored lighting for Embeddium Legacy.
///
/// Alfheim's lighting engine runs on both sides, so Sampo loads on dedicated servers too. Everything else is client
/// only and lives behind [SampoClient], and so is the Embeddium Legacy dependency.
@Mod(modid = ID, name = NAME, version = VERSION, useMetadata = true, acceptableRemoteVersions = "*",
		dependencies = "required-after:mixinbooter@[" + MIXIN_BOOTER_MINIMUM_VERSION + ",);required-client:embeddiumlegacy@[" + EMBEDDIUM_LEGACY_VERSION + ",);")
public final class Sampo {

	private static boolean isClient() {
		return FMLCommonHandler.instance().getSide().isClient();
	}

	@Mod.EventHandler
	public static void preInit(final FMLPreInitializationEvent event) {
		if (isClient())
			SampoClient.preInit(event);
	}

	@Mod.EventHandler
	public static void init(final FMLInitializationEvent event) {
		if (isClient())
			SampoClient.init(event);
	}

	@Mod.EventHandler
	public static void postInit(final FMLPostInitializationEvent event) {
		if (isClient())
			SampoClient.postInit(event);
	}
}
