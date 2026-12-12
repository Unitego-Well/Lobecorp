import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class ExportSpatialApi {
	private static final Path ROOT = Path.of("src/main/java");
	private static final String OLD = "org.unitego.lobecorp.";
	private static final String LIB = "org.unitego.seedoflight.api.";
	private static final Map<String, String> PACKAGES = Map.of(
			"api.client.render.volume", "volume", "util.client.render.volume", "volume.util", "attachment", "transform");

	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected a new export directory");
		var output = Files.createDirectory(Path.of(args[0]));
		for (var entry : PACKAGES.entrySet()) {
			var source = ROOT.resolve((OLD + entry.getKey()).replace('.', '/'));
			var destination = Files.createDirectories(output.resolve((LIB + entry.getValue()).replace('.', '/')));
			try (var files = Files.list(source)) {
				var names = entry.getKey().equals("attachment") ? List.of("LcTransform.java")
						: files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".java")).sorted().toList();
				for (var name : names) {
					String text = Files.readString(source.resolve(name));
					for (var replacement : PACKAGES.entrySet()) {
						text = text.replace(OLD + replacement.getKey(), LIB + replacement.getValue());
					}
					if (text.contains(OLD)) throw new IllegalStateException("Unexpected host dependency in " + name);
					Files.writeString(destination.resolve(name), text);
				}
			}
		}
	}
}
