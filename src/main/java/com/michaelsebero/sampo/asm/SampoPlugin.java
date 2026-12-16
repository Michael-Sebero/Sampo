package com.michaelsebero.sampo.asm;

import com.michaelsebero.sampo.SampoConstants;
import dev.redstudio.redcore.asm.RedLoadingPlugin;
import dev.redstudio.valkyrie.config.ValkyrieConfig;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import zone.rong.mixinbooter.IEarlyMixinLoader;
import zone.rong.mixinbooter.service.ModDiscoverer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/// Sampo's coremod: queues the mixins that target Minecraft itself.
///
/// Alfheim's lighting-engine mixins are added by [dev.redstudio.alfheim.Alfheim], the jar's `MixinConnector`, as
/// upstream does, so that its Phosphor/Hesperus blacklisting still runs before their configs load.
@IFMLLoadingPlugin.Name(SampoConstants.NAME)
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.michaelsebero.sampo.asm")
public final class SampoPlugin extends RedLoadingPlugin implements IEarlyMixinLoader {

	/// The mods Sampo is made of. Installing one of them next to Sampo puts two copies of the same classes on the
	/// class path, which fails in confusing ways, so refuse to start with a clear message instead.
	private static final String[] MERGED_MOD_IDS = {"alfheim", "valkyrie", "redcore"};

	/// Runs from [#getMixinConfigs()], not the constructor: coremods are built before MixinBooter's own plugin, and
	/// touching [ModDiscoverer] that early loads it in the wrong class loader and breaks MixinBooter's start-up.
	private static void refuseMergedMods() {
		final List<String> duplicates = new ArrayList<>();

		for (final String id : MERGED_MOD_IDS)
			if (ModDiscoverer.isModPresent(id))
				duplicates.add(id);

		if (!duplicates.isEmpty())
			throw new IllegalStateException(SampoConstants.NAME + " already includes Alfheim, Valkyrie and Red Core. Remove these mods from the mods folder: " + duplicates);
	}

	@Override
	public List<String> getMixinConfigs() {
		refuseMergedMods();

		return Arrays.asList("mixins.valkyrie.json", "mixins.mc67532fix.json", "mixins.sampo.json", "mixins.sampo.bugfixes.json");
	}

	@Override
	public boolean shouldMixinConfigQueue(final String mixinConfig) {
		if ("mixins.mc67532fix.json".equals(mixinConfig)) {
			ValkyrieConfig.loadEarly();
			return ValkyrieConfig.mc67532Fix.enabled;
		}

		return true;
	}
}
