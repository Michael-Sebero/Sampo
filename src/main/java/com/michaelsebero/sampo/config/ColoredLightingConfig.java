package com.michaelsebero.sampo.config;

import com.michaelsebero.sampo.SampoConstants;
import net.minecraftforge.common.config.Config;

/// `config/sampo/colored_lighting.cfg`.
@Config(modid = SampoConstants.ID, name = SampoConstants.ID + "/colored_lighting", category = "colored_lighting")
public final class ColoredLightingConfig {

	@Config.Comment("Color block light by the blocks that emit it. Needs Embeddium Legacy, and is off while a shader pack is active.")
	@Config.RequiresWorldRestart
	public static boolean enabled = true;

	@Config.Comment({"How strongly light is tinted: 0 looks like vanilla, 1 is the full color.",
			"Values above 1 exaggerate colors."})
	@Config.RangeDouble(min = 0, max = 2)
	public static double saturation = 1.0;

	@Config.Comment({"Keep the hue of light as it fades, and fade colored light towards white where other light is",
			"brighter. Off, light grows more saturated with distance (orange lava light turns deep red) and colors",
			"everything it reaches at full strength."})
	public static boolean desaturate = false;

	@Config.Comment({"Light sources with no configured color are colored by the color words in their name first",
			"(red_lamp glows red, tile.lampBlue glows blue), also checking block state values such as color=lime."})
	public static boolean colorsFromNames = true;

	@Config.Comment({"Light sources whose name has no color word are colored by the dominant color of their textures,",
			"weighted towards bright, saturated pixels so the glowing part of a block decides.",
			"Glowing warm colors (red, orange, yellow) win even when they cover less of the block."})
	public static boolean colorsFromTextures = true;

	@Config.Comment({"Translucent blocks with a color in their name or state (stained glass, modded tinted glass) tint the",
			"light that passes through them."})
	public static boolean coloredFilters = true;

	@Config.Comment({"Light colors that override everything else. One entry per line:",
			"  modid:block=#RRGGBB             every state of the block",
			"  modid:block[prop=value]=#RRGGBB only states with these properties (comma separated)",
			"Color words are accepted in place of #RRGGBB, for example minecraft:torch=orange.",
			"Use white to keep vanilla's light color for a block."})
	public static String[] emitterColors = {};

	@Config.Comment({"Light filters that override the automatic ones, in the same format as emitterColors.",
			"Light passing through the block keeps at most this much of each channel (#FF0000 lets only red through;",
			"with desaturate on, each channel keeps this fraction instead).",
			"Use none to disable a filter."})
	public static String[] filterColors = {};

	@Config.Comment({"Milliseconds per frame spent spreading colored light after chunks load.",
			"Placed and broken light sources are always handled at once; this only paces the initial fill."})
	@Config.RangeDouble(min = 0.25, max = 20)
	public static double frameBudgetMillis = 2.0;

	private ColoredLightingConfig() {
	}
}
