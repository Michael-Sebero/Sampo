package com.michaelsebero.sampo;

import com.michaelsebero.sampo.client.light.ColoredLightManager;
import dev.redstudio.valkyrie.Valkyrie;
import dev.redstudio.valkyrie.config.ValkyrieConfig;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/// Client-side initialization, kept out of [Sampo] so a dedicated server never loads client classes.
@SideOnly(Side.CLIENT)
final class SampoClient {

	private SampoClient() {
	}

	static void preInit(final FMLPreInitializationEvent event) {
		// Forge has loaded the config files by now; the early reader must not overwrite them any more
		ValkyrieConfig.markSynced();
		Valkyrie.preInit(event);
		ColoredLightManager.init();
	}

	static void init(final FMLInitializationEvent event) {
		Valkyrie.init(event);
	}

	static void postInit(final FMLPostInitializationEvent event) {
		Valkyrie.postInit(event);
	}
}
