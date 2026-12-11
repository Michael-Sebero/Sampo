package dev.redstudio.redcore;

import com.michaelsebero.sampo.SampoConstants;
import dev.redstudio.redcore.logging.RedLogger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/// Constants for the Red Core part of Sampo. Upstream generates this class with Gradle's buildconfig plugin.
public final class ProjectConstants {

	public static final String ID = "redcore";
	public static final String NAME = "Red Core";
	public static final String VERSION = "0.7.1";

	public static final Logger LOGGER = LogManager.getLogger(SampoConstants.NAME + "/" + NAME);
	public static final RedLogger RED_LOGGER = new RedLogger(SampoConstants.NAME + "/" + NAME, SampoConstants.ISSUES_URL, LOGGER);

	private ProjectConstants() {
	}
}
