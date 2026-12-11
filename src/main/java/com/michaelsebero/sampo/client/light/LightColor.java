package com.michaelsebero.sampo.client.light;

/// Packing helpers for colored light values.
///
/// Stored light is 12 bits: `red << 8 | green << 4 | blue`, each channel 0-15 like a vanilla light level. Colors that
/// describe a hue (what an emitter or filter looks like) are 24-bit `0xRRGGBB`.
public final class LightColor {

	public static final int WHITE_RGB = 0xFFFFFF;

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

	/// Per-channel minimum of a packed value and a 0-15 cap derived from a hue.
	public static int clampToFilter(final int packed, final int filterRgb) {
		return pack(Math.min(red(packed), channelTo4(filterRgb >> 16 & 0xFF)),
				Math.min(green(packed), channelTo4(filterRgb >> 8 & 0xFF)),
				Math.min(blue(packed), channelTo4(filterRgb & 0xFF)));
	}

	/// The packed light a source of `level` (0-15) emits in the hue `rgb`.
	public static int emission(final int level, final int rgb) {
		return pack(scale(level, rgb >> 16 & 0xFF), scale(level, rgb >> 8 & 0xFF), scale(level, rgb & 0xFF));
	}

	private static int scale(final int level, final int channel) {
		return (level * channel + 127) / 255;
	}

	private static int channelTo4(final int channel) {
		return (channel * 15 + 127) / 255;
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
