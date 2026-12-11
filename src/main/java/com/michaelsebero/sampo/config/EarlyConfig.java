package com.michaelsebero.sampo.config;

import com.michaelsebero.sampo.SampoConstants;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import org.jetbrains.annotations.Nullable;

import java.io.File;

/// Reads a Sampo config file before Forge has loaded configs (during coremod loading and window creation).
///
/// Forge's `@Config` files are plain [Configuration] files, so they can be read early without ConfigAnytime. Keys
/// are found by name in any category, which keeps this independent of how Forge names nested categories. A missing
/// file or key gives the default; nothing is ever written.
public final class EarlyConfig {

	private final @Nullable Configuration configuration;

	private EarlyConfig(final @Nullable Configuration configuration) {
		this.configuration = configuration;
	}

	/// @param name the file name under `config/sampo/`, without `.cfg`
	public static EarlyConfig open(final String name) {
		try {
			final File home = Launch.minecraftHome != null ? Launch.minecraftHome : new File(".");
			final File file = new File(home, "config/" + SampoConstants.ID + "/" + name + ".cfg");

			if (!file.isFile())
				return new EarlyConfig(null);

			final Configuration configuration = new Configuration(file);
			configuration.load();
			return new EarlyConfig(configuration);
		} catch (final RuntimeException | LinkageError exception) { // LinkageError: a launcher without launchwrapper's fields
			SampoConstants.LOGGER.warn("Could not read config/{}/{}.cfg early, using defaults", SampoConstants.ID, name, exception);
			return new EarlyConfig(null);
		}
	}

	public boolean getBoolean(final String key, final boolean defaultValue, final String... categoryHints) {
		final Property property = find(key, categoryHints);
		return property != null ? property.getBoolean(defaultValue) : defaultValue;
	}

	public String getString(final String key, final String defaultValue, final String... categoryHints) {
		final Property property = find(key, categoryHints);
		return property != null ? property.getString() : defaultValue;
	}

	/// @param categoryHints when given, only categories whose name ends with one of these (case-insensitive) count
	private @Nullable Property find(final String key, final String... categoryHints) {
		if (configuration == null)
			return null;

		for (final String categoryName : configuration.getCategoryNames()) {
			if (categoryHints.length > 0 && !matches(categoryName, categoryHints))
				continue;

			final ConfigCategory category = configuration.getCategory(categoryName);

			for (final Property property : category.getOrderedValues())
				if (property.getName().equalsIgnoreCase(key))
					return property;
		}

		return null;
	}

	private static boolean matches(final String categoryName, final String[] hints) {
		final String lower = categoryName.toLowerCase();

		for (final String hint : hints)
			if (lower.endsWith(hint.toLowerCase()))
				return true;

		return false;
	}
}
