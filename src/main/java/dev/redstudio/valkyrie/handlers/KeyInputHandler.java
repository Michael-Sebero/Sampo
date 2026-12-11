package dev.redstudio.valkyrie.handlers;

import com.michaelsebero.sampo.SampoConstants;
import dev.redstudio.valkyrie.keys.KeyBindings;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;

import static dev.redstudio.valkyrie.Valkyrie.MC;

/// Sampo: opens Sampo's config screen; the wireframe toggles went with the vanilla terrain and cloud renderers.
public final class KeyInputHandler {

	@SubscribeEvent
	public static void onKeyboardInput(final InputEvent.KeyInputEvent keyInputEvent) {
		if (KeyBindings.openConfig.isKeyDown())
			MC.displayGuiScreen(FMLClientHandler.instance().getGuiFactoryFor(Loader.instance().getIndexedModList().get(SampoConstants.ID)).createConfigGui(MC.currentScreen));
	}
}
