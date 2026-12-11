package com.michaelsebero.sampo.client.light;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/// Finds a light color in a name, such as a block's registry name (`red_lamp`), its translation key
/// (`tile.lampRed`) or a block state value (`color=red`).
///
/// Names are split into words at underscores, dots, colons, digits and camelCase boundaries, so `redstone_lamp`
/// yields `redstone` and `lamp` and does not read as red. Two-word colors (`light_blue`) are tried before single
/// words. The first color word found wins.
public final class ColorNames {

	private static final Map<String, Integer> WORDS = new HashMap<>();

	static {
		// The 16 dye colors, tuned to read well as light rather than as paint
		put(0xFFFFFF, "white", "snow", "pearl", "quartz");
		put(0xFF7A1E, "orange", "amber", "tangerine", "copper", "bronze");
		put(0xFF3CE6, "magenta", "fuchsia");
		put(0x6EB4FF, "light_blue", "lightblue", "sky", "skyblue", "azure", "frost", "ice", "icy", "frozen", "glacial", "cryo");
		put(0xFFE13C, "yellow", "gold", "golden", "lemon", "sun", "sunny", "glowstone", "topaz", "citrine");
		put(0x8CFF28, "lime", "chartreuse", "slime", "toxic", "radioactive", "uranium");
		put(0xFF82BE, "pink", "rose", "blossom", "sakura");
		put(0xC8C8C8, "gray", "grey", "silver", "light_gray", "light_grey", "lightgray", "lightgrey", "silver_gray");
		put(0x28F0F0, "cyan", "aqua", "teal", "turquoise", "aquamarine", "prismarine", "diamond", "soul", "warden", "sculk");
		put(0xAA3CFF, "purple", "violet", "amethyst", "lavender", "lilac", "ender", "end", "void", "portal", "plum", "mystic", "arcane");
		put(0x3250FF, "blue", "sapphire", "cobalt", "navy", "indigo", "lapis", "ocean", "marine");
		put(0xB46E32, "brown", "chocolate", "umber");
		put(0x28FF3C, "green", "emerald", "jade", "verdant", "malachite", "peridot", "forest", "olive");
		put(0x6428FF, "black", "blacklight", "ultraviolet"); // there is no black light: glow like a blacklight
		put(0xFF2A1E, "red", "crimson", "scarlet", "ruby", "garnet", "blood", "cherry", "vermilion", "infernal");

		// Things that glow in a known color
		put(0xFF6E14, "lava", "magma", "molten", "fire", "flame", "flaming", "blaze", "ember", "embers", "inferno", "burning", "hellfire", "netherrack");
		put(0xFFB45A, "candle", "lantern", "torch", "campfire");
	}

	private ColorNames() {
	}

	private static void put(final int rgb, final String... words) {
		for (final String word : words)
			WORDS.put(word, rgb);
	}

	/// @return the color of one word or `light_blue`-style pair, or -1
	public static int lookup(final String word) {
		final Integer rgb = WORDS.get(word);
		return rgb != null ? rgb : -1;
	}

	/// @param generic whether words that only describe a kind of light source (`torch`, `lantern`, ...) count. They
	///                say what a block is rather than what color its light is, so a texture sample is preferred over
	///                them and they are only a last resort.
	/// @return the color named in `text`, or -1
	public static int find(final String text, final boolean generic) {
		final List<String> words = split(text);

		for (int i = 0; i < words.size(); i++) {
			if (i + 1 < words.size()) {
				final int pair = lookup(words.get(i) + "_" + words.get(i + 1));

				if (pair != -1)
					return pair;
			}

			final String word = words.get(i);

			if (!generic && isGeneric(word))
				continue;

			final int single = lookup(word);

			if (single != -1)
				return single;
		}

		return -1;
	}

	private static boolean isGeneric(final String word) {
		switch (word) {
			case "candle":
			case "lantern":
			case "torch":
			case "campfire":
				return true;
			default:
				return false;
		}
	}

	/// Splits `modid:someRedLamp_2.lit` into `modid`, `some`, `red`, `lamp`, `lit`.
	static List<String> split(final String text) {
		final List<String> words = new ArrayList<>();
		final StringBuilder current = new StringBuilder();

		for (int i = 0; i < text.length(); i++) {
			final char c = text.charAt(i);

			if (!Character.isLetter(c)) {
				flush(words, current);
				continue;
			}

			if (Character.isUpperCase(c) && current.length() > 0 && Character.isLowerCase(current.charAt(current.length() - 1)))
				flush(words, current);

			current.append(c);
		}

		flush(words, current);
		return words;
	}

	private static void flush(final List<String> words, final StringBuilder current) {
		if (current.length() > 0) {
			words.add(current.toString().toLowerCase(Locale.ROOT));
			current.setLength(0);
		}
	}
}
