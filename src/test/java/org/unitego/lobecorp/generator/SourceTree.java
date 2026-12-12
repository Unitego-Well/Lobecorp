package org.unitego.lobecorp.generator;

import java.nio.file.Files;
import java.nio.file.Path;

public final class SourceTree {
	private SourceTree() {}

	public static Path resolve(Path path) {
		for (var directory = Path.of("").toAbsolutePath(); directory != null; directory = directory.getParent()) {
			if (Files.isRegularFile(directory.resolve("settings.gradle.kts"))
					&& Files.isDirectory(directory.resolve("src/main/resources"))) {
				return directory.resolve(path);
			}
		}
		throw new IllegalStateException("Cannot find Lobecorp source tree from " + Path.of("").toAbsolutePath());
	}
}
