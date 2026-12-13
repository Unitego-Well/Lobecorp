import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class VerifyModExports {
	private static final Set<String> TEXT = Set.of("json", "glsl", "mcmeta");
	private final Set<Path> targets = new HashSet<>();
	private final List<String> differences = new ArrayList<>();

	public static void main(String[] args) throws IOException {
		if (args.length != 0) throw new IllegalArgumentException("Run from the integration project without arguments");
		var directory = Files.createTempDirectory(Files.createDirectories(Path.of("build")), "mod-exports-");
		var resources = directory.resolve("resources");
		ExportModResources.main(new String[]{resources.toString()});
		var verification = new VerifyModExports();
		for (var project : List.of("SeedOfLight", "EGO-Abnormalities", "EGO-Curios", "EGO-Equipment", "Containment")) {
			verification.compare(resources.resolve(project), Path.of("..", project, "src/main/resources"));
		}
		if (!verification.differences.isEmpty()) throw new IllegalStateException(String.join("\n", verification.differences));
		System.out.println("Verified " + verification.targets.size() + " exports from " + directory);
	}

	private void compare(Path source, Path destination) throws IOException {
		try (var paths = Files.walk(source)) {
			for (var file : paths.filter(Files::isRegularFile).toList()) {
				var target = destination.resolve(source.relativize(file));
				if (!targets.add(target)) throw new IllegalStateException("Duplicate export: " + target);
				if (!Files.isRegularFile(target)) differences.add("Missing: " + target);
				else if (!matches(file, target)) differences.add("Changed: " + target);
			}
		}
	}

	private static boolean matches(Path source, Path target) throws IOException {
		if (Files.mismatch(source, target) == -1) return true;
		var name = source.getFileName().toString();
		return TEXT.contains(name.substring(name.lastIndexOf('.') + 1))
				&& Files.readString(source).replace("\r\n", "\n").equals(Files.readString(target).replace("\r\n", "\n"));
	}
}
