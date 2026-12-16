package com.michaelsebero.sampo.asm;

import com.michaelsebero.sampo.config.EarlyConfig;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Applies each mixin of `mixins.sampo.bugfixes.json` only when its fix is turned on in
/// [com.michaelsebero.sampo.config.BugFixesConfig]. Mixins are chosen before Forge loads configs, so the file is read
/// with [EarlyConfig]; every fix is on by default.
public final class BugFixesMixinPlugin implements IMixinConfigPlugin {

	private static final String PACKAGE = "com.michaelsebero.sampo.mixin.bugfix.";

	/// Mixin class (without the package) to the config key that turns it on.
	private static final Map<String, String> KEYS = new HashMap<>();

	static {
		KEYS.put("EntityRendererFogBrightnessMixin", "fogIgnoresCameraLight");
		KEYS.put("EntityRendererLowRenderDistanceSkyMixin", "skyAtLowRenderDistance");
		KEYS.put("GameSettingsLowRenderDistanceCloudsMixin", "skyAtLowRenderDistance");
		KEYS.put("RenderGuardianMixin", "guardianBeamState");
		KEYS.put("LayerSpiderEyesMixin", "burningMobEyes");
		KEYS.put("LayerEndermanEyesMixin", "burningMobEyes");
		KEYS.put("RenderXPOrbMixin", "experienceOrbShading");
		KEYS.put("ParticleFireworkOverlayMixin", "fireworkFlashBrightness");
		KEYS.put("GuiIngameVignetteMixin", "vignetteAdaptsEveryTick");
	}

	private EarlyConfig config;

	@Override
	public void onLoad(final String mixinPackage) {
		config = EarlyConfig.open("bug_fixes");
	}

	@Override
	public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
		final String key = KEYS.get(mixinClassName.startsWith(PACKAGE) ? mixinClassName.substring(PACKAGE.length()) : mixinClassName);

		return key == null || config.getBoolean(key, true);
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
	}
}
