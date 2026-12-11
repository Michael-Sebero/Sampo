package dev.redstudio.valkyrie;

import com.michaelsebero.sampo.SampoConstants;
import dev.redstudio.redcore.logging.RedLogger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/// Constants for the Valkyrie part of Sampo.
///
/// `ID` stays `valkyrie` because it is the namespace of Valkyrie's assets (icons, title logo). Config and key
/// bindings belong to the `sampo` mod container, see [SampoConstants#ID].
public final class ProjectConstants {

	public static final String ID = "valkyrie";
	public static final String NAME = "Valkyrie";
	public static final String VERSION = SampoConstants.VERSION;

	public static final Logger LOGGER = LogManager.getLogger(SampoConstants.NAME + "/" + NAME);

	public static final String[] VALKYRIE_RECOMFORT_MESSAGES = new String[]{
			"Exception encountered! Fear not, for Valkyries fear no code.",
			"Forge ahead! A Valkyrie's mettle is tested by challenges.",
			"Patience, as Valkyries know, leads to triumph in the end.",
			"A glitch in the matrix? Valkyries are skilled in rewriting fate.",
			"Hold your ground! Valkyries embrace challenges as opportunities.",
			"Remember, even Valkyries stumble before they learn to fly gracefully."
	};

	public static final RedLogger RED_LOGGER = new RedLogger(SampoConstants.NAME + "/" + NAME, SampoConstants.ISSUES_URL, LOGGER, VALKYRIE_RECOMFORT_MESSAGES);

	private ProjectConstants() {
	}
}
