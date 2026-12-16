package com.michaelsebero.sampo.config;

import com.michaelsebero.sampo.SampoConstants;
import net.minecraftforge.common.config.Config;

/// `config/sampo/bug_fixes.cfg`: Sampo's own fixes for vanilla lighting and rendering bugs, each of which can be
/// turned off. They are mixins, so a change takes effect after restarting the game; the values are read before Forge
/// loads configs, see [com.michaelsebero.sampo.asm.BugFixesMixinPlugin].
@Config(modid = SampoConstants.ID, name = SampoConstants.ID + "/bug_fixes", category = "bug_fixes")
public final class BugFixesConfig {

	@Config.Comment({"MC-31681, MC-118971: fog and the sky darken when the camera is indoors, under trees or inside a",
			"block, at render distances below 32 chunks. Fog and sky now keep their color as they do at 32 chunks."})
	@Config.RequiresMcRestart
	public static boolean fogIgnoresCameraLight = true;

	@Config.Comment({"MC-123654, MC-41822: below 4 chunks of render distance the sun, moon, stars, sky and clouds are",
			"not drawn, and below 6 chunks the End sky shows black squares and triangles."})
	@Config.RequiresMcRestart
	public static boolean skyAtLowRenderDistance = true;

	@Config.Comment("MC-79867: a guardian's beam leaves lighting off, so entities drawn after it look too bright and flat.")
	@Config.RequiresMcRestart
	public static boolean guardianBeamState = true;

	@Config.Comment("MC-69696: the fire on burning spiders, cave spiders and endermen is drawn too dark.")
	@Config.RequiresMcRestart
	public static boolean burningMobEyes = true;

	@Config.Comment("MC-108003: experience orbs turn dark when seen from above or below.")
	@Config.RequiresMcRestart
	public static boolean experienceOrbShading = true;

	@Config.Comment("MC-4544: the flash of an exploding firework is shaded by the light where it bursts, so it is dark at night.")
	@Config.RequiresMcRestart
	public static boolean fireworkFlashBrightness = true;

	@Config.Comment({"MC-75465: the darkness vignette only adapts to the light level while the HUD is shown, and faster at",
			"higher frame rates. It now adapts every game tick."})
	@Config.RequiresMcRestart
	public static boolean vignetteAdaptsEveryTick = true;

	private BugFixesConfig() {
	}
}
