package dev.redstudio.valkyrie.asm;

import dev.redstudio.valkyrie.config.ValkyrieConfig;
import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Arrays;
import java.util.List;

/// Mixins into other mods, queued once the mod list is known.
///
/// Sampo: OptiFine is not checked any more; Embeddium Legacy, which Sampo requires, does not run alongside it.
public final class ValkyrieLateMixinLoader implements ILateMixinLoader {

	@Override
	public List<String> getMixinConfigs() {
		return Arrays.asList("mixins.valkyrieOptifineAndEssentialIncompatible.json", "mixins.tinyinv.json", "mixins.tinyinvmc67532fix.json", "mixins.appleskinmc67532fix.json", "mixins.mantlemc67532fix.json", "mixins.overloadedarmorbarmc67532fix.json");
	}

	@Override
	public boolean shouldMixinConfigQueue(String mixinConfig) {
		ValkyrieConfig.loadEarly();

		switch (mixinConfig) {
			case "mixins.tinyinv.json":
				return Loader.isModLoaded("tinyinv");
			case "mixins.tinyinvmc67532fix.json":
				return Loader.isModLoaded("tinyinv") && ValkyrieConfig.mc67532Fix.enabled;
			case "mixins.appleskinmc67532fix.json":
				return Loader.isModLoaded("appleskin") && ValkyrieConfig.mc67532Fix.enabled;
			case "mixins.mantlemc67532fix.json":
				return Loader.isModLoaded("mantle") && ValkyrieConfig.mc67532Fix.enabled;
			case "mixins.overloadedarmorbarmc67532fix.json":
				return Loader.isModLoaded("overpoweredarmorbar") && ValkyrieConfig.mc67532Fix.enabled;
			case "mixins.valkyrieOptifineAndEssentialIncompatible.json":
				return !Loader.isModLoaded("essential");
			default:
				return true;
		}
	}
}
