package dev.redstudio.valkyrie.handlers;

import dev.redstudio.redcore.utils.OptiNotFine;
import dev.redstudio.valkyrie.Valkyrie;
import dev.redstudio.valkyrie.gui.WarningScreen;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/// Sampo: the cloud colour updates and the settings that were forced every five ticks (VBOs, mipmap level, vanilla
/// clouds off) were removed. Embeddium Legacy owns those settings now.
public final class ClientEventHandler {

	@SubscribeEvent
	public static void onGuiOpenEvent(final GuiOpenEvent guiOpenEvent) {
		if (!(guiOpenEvent.getGui() instanceof GuiMainMenu) || Valkyrie.warningShown || Valkyrie.snoozerFile.exists())
			return;

		final List<String> messages = new ArrayList<>();

		if (OptiNotFine.isOptiFineInstalled()) {
			messages.add("OptiFine is installed.");
			messages.add("OptiFine is not compatible with Embeddium Legacy, which Sampo requires.");
			messages.add("Remove OptiFine; Embeddium Legacy and Oculus Legacy replace it.");

			messages.add("");
			messages.add("");
		}

		if (Loader.isModLoaded("essential")) {
			messages.add("Essential is installed.");
			messages.add("When Essential is installed, parts of Valkyrie will be disabled.");
			messages.add("This will reduce the benefits of Valkyrie.");

			messages.add("");
			messages.add("");
		}

		if (messages.isEmpty())
			return;

		guiOpenEvent.setGui(new WarningScreen(messages));
		Valkyrie.warningShown = true;
	}
}
