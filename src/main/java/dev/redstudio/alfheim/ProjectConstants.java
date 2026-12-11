package dev.redstudio.alfheim;

import com.michaelsebero.sampo.SampoConstants;
import dev.redstudio.redcore.logging.RedLogger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/// Constants for the Alfheim part of Sampo.
///
/// Upstream generates this class with Gradle's buildconfig plugin. Sampo writes it by hand so that one jar can hold
/// three upstream projects; the version is Sampo's.
public final class ProjectConstants {

	public static final String ID = "alfheim";
	public static final String NAME = "Alfheim";
	public static final String VERSION = SampoConstants.VERSION;

	public static final Logger LOGGER = LogManager.getLogger(SampoConstants.NAME + "/" + NAME);
	public static final RedLogger RED_LOGGER = new RedLogger(SampoConstants.NAME + "/" + NAME, SampoConstants.ISSUES_URL, LOGGER);

	private ProjectConstants() {
	}
}
