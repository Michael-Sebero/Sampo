package dev.redstudio.valkyrie;

import dev.redstudio.redcore.ticking.RedClientTicker;
import dev.redstudio.valkyrie.handlers.*;
import dev.redstudio.valkyrie.keys.KeyBindings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.*;

import java.io.File;

import static dev.redstudio.valkyrie.ProjectConstants.NAME;

//   /$$    /$$          /$$ /$$                           /$$
//  | $$   | $$         | $$| $$                          |__/
//  | $$   | $$ /$$$$$$ | $$| $$   /$$ /$$   /$$  /$$$$$$  /$$  /$$$$$$
//  |  $$ / $$/|____  $$| $$| $$  /$$/| $$  | $$ /$$__  $$| $$ /$$__  $$
//   \  $$ $$/  /$$$$$$$| $$| $$$$$$/ | $$  | $$| $$  \__/| $$| $$$$$$$$
//    \  $$$/  /$$__  $$| $$| $$_  $$ | $$  | $$| $$      | $$| $$_____/
//     \  $/  |  $$$$$$$| $$| $$ \  $$|  $$$$$$$| $$      | $$|  $$$$$$$
//      \_/    \_______/|__/|__/  \__/ \____  $$|__/      |__/ \_______/
//                                     /$$  | $$
//                                    |  $$$$$$/
//                                     \______/
/// Valkyrie's client-side initialization.
///
/// Sampo: no longer a `@Mod`. [com.michaelsebero.sampo.Sampo] calls these methods on the client only. Valkyrie's
/// cloud renderer, fog renderer and terrain-iteration optimizations were removed because Embeddium Legacy, which Sampo
/// requires, replaces the vanilla terrain renderer and provides its own clouds and fog.
public final class Valkyrie {

	public static boolean warningShown = false;

	public static File snoozerFile;

	public static final Minecraft MC = Minecraft.getMinecraft();

	private Valkyrie() {
	}

	public static void preInit(final FMLPreInitializationEvent preInitializationEvent) {
		snoozerFile = new File(preInitializationEvent.getModConfigurationDirectory() + "/" + NAME + " Snoozer.txt");
	}

	public static void init(final FMLInitializationEvent initializationEvent) {
		MinecraftForge.EVENT_BUS.register(ClientEventHandler.class);
		MinecraftForge.EVENT_BUS.register(KeyInputHandler.class);

		KeyBindings.init();

		GameSettings.Options.RENDER_DISTANCE.setValueMax(63);
	}

	public static void postInit(final FMLPostInitializationEvent postInitializationEvent) {
		RedClientTicker.startClientTicker();
	}
}
