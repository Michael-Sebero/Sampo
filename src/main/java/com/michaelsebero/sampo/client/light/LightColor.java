package com.michaelsebero.sampo.client.light;

/// Packing helpers for colored light values.
///
/// Stored light is 12 bits: `red << 8 | green << 4 | blue`, each channel 0-15. Colors that describe a hue (what an
/// emitter or filter looks like) are 24-bit `0xRRGGBB`.
///
/// Channels are stored on a log scale: a channel [#LOG_STEPS] below the brightest one carries half its intensity, so
/// the strongest channel is the light level and the others say how much weaker they are. Spreading subtracts the same
/// amount from every channel, which on this scale keeps the ratios between them, so light keeps its hue as it fades.
/// (Stored linearly, orange lava light at 15, 6, 1 would be a pure red 9, 0, 0 six blocks away.) A channel of 0 is
/// no light at all.
public final class LightColor {

	public static final int WHITE_RGB = 0xFFFFFF;

	/// Channel steps per halving of intensity. More steps resolve hues more finely, fewer let weak channels travel
	/// further before they reach 0.
	public static final int LOG_STEPS = 4;

	/// `2^(-d / LOG_STEPS)` for a channel `d` steps below the brightest.
	private static final float[] RELATIVE_INTENSITY = new float[16];

	static {
		for (int d = 0; d < 16; d++)
			RELATIVE_INTENSITY[d] = (float) Math.pow(2, -d / (double) LOG_STEPS);
	}

	private LightColor() {
	}

	public static int pack(final int red, final int green, final int blue) {
		return red << 8 | green << 4 | blue;
	}

	public static int red(final int packed) {
		return packed >>> 8 & 0xF;
	}

	public static int green(final int packed) {
		return packed >>> 4 & 0xF;
	}

	public static int blue(final int packed) {
		return packed & 0xF;
	}

	/// Per-channel maximum of two packed values.
	public static int max(final int a, final int b) {
		return pack(Math.max(red(a), red(b)), Math.max(green(a), green(b)), Math.max(blue(a), blue(b)));
	}

	/// Each channel reduced by `amount`, not below zero.
	public static int attenuate(final int packed, final int amount) {
		return pack(Math.max(0, red(packed) - amount), Math.max(0, green(packed) - amount), Math.max(0, blue(packed) - amount));
	}

	/// Light passed through a filter of hue `filterRgb`: each channel keeps the fraction of its intensity the filter
	/// lets through (255 all of it, 0 none).
	public static int filter(final int packed, final int filterRgb) {
		return pack(Math.max(0, red(packed) - logSteps(filterRgb >> 16 & 0xFF, 255)),
				Math.max(0, green(packed) - logSteps(filterRgb >> 8 & 0xFF, 255)),
				Math.max(0, blue(packed) - logSteps(filterRgb & 0xFF, 255)));
	}

	/// The packed light a source of `level` (0-15) emits in the hue `rgb`.
	public static int emission(final int level, final int rgb) {
		final int r = rgb >> 16 & 0xFF;
		final int g = rgb >> 8 & 0xFF;
		final int b = rgb & 0xFF;
		final int max = Math.max(r, Math.max(g, b));

		if (level <= 0 || max == 0)
			return 0;

		return pack(Math.max(0, level - logSteps(r, max)), Math.max(0, level - logSteps(g, max)), Math.max(0, level - logSteps(b, max)));
	}

	/// How many [#LOG_STEPS] `channel` lies below `max`; 15 (nothing left) for 0.
	private static int logSteps(final int channel, final int max) {
		if (channel <= 0)
			return 15;

		if (channel >= max)
			return 0;

		return Math.min(15, (int) Math.round(-LOG_STEPS * Math.log(channel / (double) max) / Math.log(2)));
	}

	/// The light level of a packed value: its brightest channel.
	public static int level(final int packed) {
		return Math.max(red(packed), Math.max(green(packed), blue(packed)));
	}

	/// The linear intensity (0-1) of a stored channel relative to the brightest channel `level` of the same value.
	public static float relativeIntensity(final int channel, final int level) {
		return channel <= 0 ? 0 : RELATIVE_INTENSITY[level - channel];
	}

	/// Scales a hue so its brightest channel is 255; black stays black.
	public static int normalize(final int rgb) {
		final int r = rgb >> 16 & 0xFF;
		final int g = rgb >> 8 & 0xFF;
		final int b = rgb & 0xFF;
		final int max = Math.max(r, Math.max(g, b));

		if (max == 0)
			return 0;

		return rgb(r * 255 / max, g * 255 / max, b * 255 / max);
	}

	public static int rgb(final int r, final int g, final int b) {
		return clamp255(r) << 16 | clamp255(g) << 8 | clamp255(b);
	}

	private static int clamp255(final int value) {
		return value < 0 ? 0 : Math.min(value, 255);
	}

	/// Parses `#RRGGBB`, `RRGGBB` or a color word known to [ColorNames]. Returns -1 when it is neither.
	public static int parse(final String text) {
		final String trimmed = text.trim();
		final String hex = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;

		if (hex.length() == 6) {
			try {
				return Integer.parseInt(hex, 16);
			} catch (final NumberFormatException ignored) {
				// not hex, try a name
			}
		}

		return ColorNames.lookup(trimmed.toLowerCase().replace(' ', '_'));
	}
}
