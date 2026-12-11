package com.michaelsebero.sampo.client.light;

import com.michaelsebero.sampo.SampoConstants;
import com.michaelsebero.sampo.config.ColoredLightingConfig;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/// Decides what color a block's light is (as an emitter) and what color it lets through (as a filter).
///
/// An emitter's color is the first of:
/// 1. an entry in `emitterColors` in the config;
/// 2. Sampo's built-in color for a vanilla block;
/// 3. a color word in the block's state values, registry name or translation key (`red_lamp` is red);
/// 4. the dominant color of the block's textures (see [TextureColorSampler]);
/// 5. a word that only names a kind of light (`lantern`, `torch`), which gives a warm color;
/// 6. white, which looks exactly like vanilla light.
///
/// Main thread only. Results are cached per block state and dropped when resources or the config change.
public final class EmitterColors {

	/// Marks "no filter" in the filter cache.
	private static final int NO_FILTER = -1;

	private static final Map<String, Integer> BUILT_IN_EMITTERS = new HashMap<>();

	static {
		BUILT_IN_EMITTERS.put("minecraft:torch", LightColor.WHITE_RGB); // vanilla's own warm light
		BUILT_IN_EMITTERS.put("minecraft:lit_pumpkin", 0xFFA03C);
		BUILT_IN_EMITTERS.put("minecraft:glowstone", 0xFFD98C);
		BUILT_IN_EMITTERS.put("minecraft:lava", 0xFF6E14);
		BUILT_IN_EMITTERS.put("minecraft:flowing_lava", 0xFF6E14);
		BUILT_IN_EMITTERS.put("minecraft:fire", 0xFF8C28);
		BUILT_IN_EMITTERS.put("minecraft:magma", 0xFF5A14);
		BUILT_IN_EMITTERS.put("minecraft:lit_furnace", 0xFF8C28);
		BUILT_IN_EMITTERS.put("minecraft:redstone_torch", 0xFF2014);
		BUILT_IN_EMITTERS.put("minecraft:lit_redstone_ore", 0xFF2014);
		BUILT_IN_EMITTERS.put("minecraft:powered_repeater", 0xFF2014);
		BUILT_IN_EMITTERS.put("minecraft:powered_comparator", 0xFF2014);
		BUILT_IN_EMITTERS.put("minecraft:lit_redstone_lamp", 0xFFB45A);
		BUILT_IN_EMITTERS.put("minecraft:sea_lantern", 0x96E6FF);
		BUILT_IN_EMITTERS.put("minecraft:end_rod", 0xFFF0FF);
		BUILT_IN_EMITTERS.put("minecraft:beacon", 0xB4F0FF);
		BUILT_IN_EMITTERS.put("minecraft:portal", 0xAA3CFF);
		BUILT_IN_EMITTERS.put("minecraft:end_portal", 0x8C3CFF);
		BUILT_IN_EMITTERS.put("minecraft:end_gateway", 0x8C3CFF);
		BUILT_IN_EMITTERS.put("minecraft:ender_chest", 0x7846FF);
		BUILT_IN_EMITTERS.put("minecraft:dragon_egg", 0xAA3CFF);
		BUILT_IN_EMITTERS.put("minecraft:brewing_stand", 0xFFDC50);
		BUILT_IN_EMITTERS.put("minecraft:brown_mushroom", 0xFFC882);
	}

	private final Map<IBlockState, Integer> emitterCache = new IdentityHashMap<>();
	private final Map<IBlockState, Integer> filterCache = new IdentityHashMap<>();

	private final List<Override> emitterOverrides = new ArrayList<>();
	private final List<Override> filterOverrides = new ArrayList<>();

	public EmitterColors() {
		reload();
	}

	/// Re-reads the overrides from the config and forgets every cached color.
	public void reload() {
		emitterCache.clear();
		filterCache.clear();
		parseOverrides(ColoredLightingConfig.emitterColors, emitterOverrides, "emitterColors");
		parseOverrides(ColoredLightingConfig.filterColors, filterOverrides, "filterColors");
	}

	/// @return the hue (`0xRRGGBB`) of the light `state` emits
	public int emitterColor(final IBlockState state) {
		final Integer cached = emitterCache.get(state);

		if (cached != null)
			return cached;

		final int color = resolveEmitter(state);
		emitterCache.put(state, color);
		return color;
	}

	/// @return the hue light keeps when passing through `state`, or -1 when it passes unchanged
	public int filterColor(final IBlockState state) {
		final Integer cached = filterCache.get(state);

		if (cached != null)
			return cached;

		final int color = resolveFilter(state);
		filterCache.put(state, color);
		return color;
	}

	private int resolveEmitter(final IBlockState state) {
		final int configured = findOverride(emitterOverrides, state);

		if (configured != Integer.MIN_VALUE)
			return configured == NO_FILTER ? LightColor.WHITE_RGB : configured;

		final ResourceLocation id = state.getBlock().getRegistryName();
		final Integer builtIn = id != null ? BUILT_IN_EMITTERS.get(id.toString()) : null;

		if (builtIn != null)
			return builtIn;

		if (ColoredLightingConfig.colorsFromNames) {
			final int named = colorFromNames(state, false);

			if (named != -1)
				return LightColor.normalize(named);
		}

		if (ColoredLightingConfig.colorsFromTextures) {
			final int sampled = TextureColorSampler.sample(state);

			if (sampled != -1)
				return sampled;
		}

		if (ColoredLightingConfig.colorsFromNames) {
			final int generic = colorFromNames(state, true);

			if (generic != -1)
				return LightColor.normalize(generic);
		}

		return LightColor.WHITE_RGB;
	}

	private int resolveFilter(final IBlockState state) {
		final int configured = findOverride(filterOverrides, state);

		if (configured != Integer.MIN_VALUE)
			return configured;

		if (!ColoredLightingConfig.coloredFilters)
			return NO_FILTER;

		// Only see-through blocks filter; opaque ones block light anyway
		if (state.isOpaqueCube() || state.getLightOpacity() >= 15)
			return NO_FILTER;

		final int named = colorFromNames(state, false);

		// White and gray glass would only dim light, which their opacity already does
		if (named == -1 || isNeutral(named))
			return NO_FILTER;

		return LightColor.normalize(named);
	}

	/// Looks for a color word in the state's values, then the registry name, then the translation key.
	private static int colorFromNames(final IBlockState state, final boolean generic) {
		for (final Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
			final Comparable<?> value = entry.getValue();

			if (value instanceof EnumDyeColor) {
				final int dye = LightColor.parse(((EnumDyeColor) value).getName());

				if (dye != -1)
					return dye;
			}

			final String name = value instanceof IStringSerializable ? ((IStringSerializable) value).getName() : String.valueOf(value);

			// Boolean and numeric properties (lit=true, level=3) never name a color
			if (value instanceof Boolean || value instanceof Number)
				continue;

			final int color = ColorNames.find(name, false);

			if (color != -1)
				return color;
		}

		final Block block = state.getBlock();
		final ResourceLocation id = block.getRegistryName();

		if (id != null) {
			final int color = ColorNames.find(id.getPath(), generic);

			if (color != -1)
				return color;
		}

		return ColorNames.find(block.getTranslationKey(), generic);
	}

	private static boolean isNeutral(final int rgb) {
		final int r = rgb >> 16 & 0xFF;
		final int g = rgb >> 8 & 0xFF;
		final int b = rgb & 0xFF;
		return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 40;
	}

	// ----- config overrides -------------------------------------------------------------------------------------

	/// One `modid:block[prop=value,...]=color` line.
	private static final class Override {

		final String blockId;
		final Map<String, String> properties;
		final int color;

		Override(final String blockId, final Map<String, String> properties, final int color) {
			this.blockId = blockId;
			this.properties = properties;
			this.color = color;
		}

		boolean matches(final IBlockState state) {
			final ResourceLocation id = state.getBlock().getRegistryName();

			if (id == null || !id.toString().equals(blockId))
				return false;

			for (final Map.Entry<String, String> wanted : properties.entrySet()) {
				boolean found = false;

				for (final Map.Entry<IProperty<?>, Comparable<?>> actual : state.getProperties().entrySet()) {
					if (actual.getKey().getName().equals(wanted.getKey()) && valueName(actual.getKey(), actual.getValue()).equals(wanted.getValue())) {
						found = true;
						break;
					}
				}

				if (!found)
					return false;
			}

			return true;
		}

		@SuppressWarnings({"unchecked", "rawtypes"})
		private static String valueName(final IProperty property, final Comparable value) {
			return property.getName(value);
		}
	}

	/// @return the color of the most specific matching override, [#NO_FILTER] for `none`, or `Integer.MIN_VALUE`
	private static int findOverride(final List<Override> overrides, final IBlockState state) {
		Override best = null;

		for (final Override override : overrides)
			if (override.matches(state) && (best == null || override.properties.size() > best.properties.size()))
				best = override;

		return best != null ? best.color : Integer.MIN_VALUE;
	}

	private static void parseOverrides(final String[] lines, final List<Override> into, final String option) {
		into.clear();

		for (final String raw : lines) {
			final String line = raw.trim();

			if (line.isEmpty() || line.startsWith("#") && line.indexOf('=') < 0)
				continue;

			final Override parsed = parseOverride(line);

			if (parsed == null)
				SampoConstants.LOGGER.warn("Ignoring {} entry \"{}\": expected modid:block[prop=value]=#RRGGBB", option, line);
			else
				into.add(parsed);
		}
	}

	private static @Nullable Override parseOverride(final String line) {
		final int equals = line.lastIndexOf('=');

		if (equals <= 0)
			return null;

		String target = line.substring(0, equals).trim();
		final String colorText = line.substring(equals + 1).trim();
		final Map<String, String> properties = new HashMap<>();

		final int bracket = target.indexOf('[');

		if (bracket >= 0) {
			if (!target.endsWith("]"))
				return null;

			for (final String pair : target.substring(bracket + 1, target.length() - 1).split(",")) {
				final String[] keyValue = pair.split("=", 2);

				if (keyValue.length != 2)
					return null;

				properties.put(keyValue[0].trim(), keyValue[1].trim());
			}

			target = target.substring(0, bracket).trim();
		}

		if (!target.contains(":"))
			target = "minecraft:" + target;

		final int color = "none".equalsIgnoreCase(colorText) ? NO_FILTER : LightColor.parse(colorText);

		if (color == -1 && !"none".equalsIgnoreCase(colorText))
			return null;

		return new Override(new ResourceLocation(target).toString(), properties, color);
	}
}
