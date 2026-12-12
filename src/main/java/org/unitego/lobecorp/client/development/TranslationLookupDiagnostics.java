package org.unitego.lobecorp.client.development;

import net.neoforged.fml.loading.FMLEnvironment;
import org.unitego.lobecorp.Lobecorp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public final class TranslationLookupDiagnostics {
	private static final Set<String> OBSERVED = new HashSet<>();
	private static Path logFile;
	private static String currentLanguage = "unknown";
	private static boolean started;

	private TranslationLookupDiagnostics() {
	}

	public static synchronized void start(Path gameDirectory) {
		if (FMLEnvironment.isProduction() || started) {
			return;
		}
		started = true;
		OBSERVED.clear();
		logFile = gameDirectory.resolve("logs/lobecorp-translation-lookup.log");
		try {
			Files.createDirectories(logFile.getParent());
			Files.writeString(logFile, "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
		} catch (IOException exception) {
			Lobecorp.LOGGER.warn("Failed to clear translation lookup log: {}", logFile, exception);
		}
	}

	public static synchronized void setLanguage(String language) {
		if (!FMLEnvironment.isProduction()) {
			currentLanguage = language;
		}
	}

	public static synchronized void observe(String key, boolean present) {
		if (present || FMLEnvironment.isProduction() || !started
				|| !OBSERVED.add(currentLanguage + "\u0000" + key)) {
			return;
		}
		try {
			Files.writeString(logFile, LocalDateTime.now() + " language=" + currentLanguage
							+ " missing_key=" + key + System.lineSeparator(),
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException exception) {
			Lobecorp.LOGGER.warn("Failed to write translation lookup log: {}", logFile, exception);
		}
	}

}
