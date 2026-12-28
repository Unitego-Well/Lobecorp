import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

public final class MigrationAudit {
	private static final Path HOST = Path.of("src/main/java/org/unitego/lobecorp");
	private static final Path MATRIX = Path.of("docs/architecture/migration-matrix.md");
	private static final Set<String> PROJECTS = Set.of("SeedOfLight", "EGO-Abnormalities", "EGO-Equipment", "EGO-Curios", "Containment", "Lobecorp");
	private static final Set<String> STATES = Set.of("通过", "差异", "简化", "缺失", "留宿主");
	private static final Pattern IMPORT = Pattern.compile("(?m)^\\s*import\\s+(?:static\\s+)?(org\\.unitego\\.[\\w.]+)(?:\\.\\*)?;");
	private final Map<String, Domain> prefixes = new TreeMap<>();
	private final Map<String, Set<String>> classes = new TreeMap<>();
	private final Map<String, String> packages = new HashMap<>();
	private final Set<String> tests = new HashSet<>();
	private final List<String> errors = new ArrayList<>();

	private record Domain(String id, String owner, String state) {}

	public static void main(String[] args) throws IOException {
		if (args.length != 0) throw new IllegalArgumentException("Run from the integration project without arguments");
		var audit = new MigrationAudit();
		for (var project : PROJECTS) audit.index(project);
		audit.rules();
		audit.inventory();
		if (!audit.errors.isEmpty()) throw new IllegalStateException(String.join("\n", audit.errors));
	}

	private static List<Path> sources(Path root) throws IOException {
		try (var paths = Files.walk(root)) {
			return paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".java")).sorted().toList();
		}
	}

	private void index(String project) throws IOException {
		var names = new HashSet<String>();
		classes.put(project, names);
		var root = Path.of("..", project, "src");
		for (var obsolete : List.of("generated/spatial", "generated/spatialTest")) {
			var old = root.resolve(obsolete);
			if (Files.isDirectory(old) && !sources(old).isEmpty()) errors.add("Obsolete generated sources: " + old);
		}
		for (var sourceSet : List.of("main/java", "test/java", "assemblyTest/java", "headless/java", "clientSmoke/java")) {
			var directory = root.resolve(sourceSet);
			if (!Files.isDirectory(directory)) continue;
			for (var file : sources(directory)) {
				var name = file.getFileName().toString().replaceFirst("\\.java$", "");
				if (!sourceSet.equals("main/java")) {
					tests.add(name);
					continue;
				}
				names.add(name);
				if (project.equals("Lobecorp")) continue;
				var parent = directory.relativize(file.getParent()).toString().replace('\\', '.').replace('/', '.');
				var previous = packages.putIfAbsent(parent, project);
				if (previous != null && !project.equals(previous)) errors.add("Split package " + parent);
			}
		}
	}

	private void rules() throws IOException {
		var ids = new HashSet<String>();
		for (var line : Files.readAllLines(MATRIX)) {
			if (!line.matches("^\\| [A-Z][0-9]{2} .*")) continue;
			var columns = line.substring(1, line.length() - 1).split("\\s*\\|\\s*", -1);
			if (columns.length != 7) throw new IllegalArgumentException(line);
			var domain = new Domain(columns[0].strip(), columns[2], columns[3]);
			if (!ids.add(domain.id) || !PROJECTS.contains(domain.owner) || !STATES.contains(domain.state)) errors.add(line);
			if (!domain.state.equals("缺失") && !classes.getOrDefault(domain.owner, Set.of()).contains(columns[4])) errors.add("Missing implementation " + columns[4]);
			if (!columns[5].equals("-") && !tests.contains(columns[5])) errors.add("Missing test " + columns[5]);
			if (domain.state.equals("通过") && columns[5].equals("-")) errors.add("Missing evidence " + domain.id);
			for (var prefix : columns[1].split(" +")) {
				if (prefixes.putIfAbsent(prefix, domain) != null) errors.add("Duplicate prefix " + prefix);
			}
		}
	}

	private void inventory() throws IOException {
		var unused = new HashSet<>(prefixes.keySet());
		var report = new ArrayList<String>();
		report.add("domain\towner\tstatus\tsource");
		var counts = new TreeMap<String, Integer>();
		for (var file : sources(HOST)) {
			var path = HOST.relativize(file).toString().replace('\\', '/');
			var prefix = path;
			while (!prefixes.containsKey(prefix) && prefix.contains("/")) prefix = prefix.substring(0, prefix.lastIndexOf('/'));
			var domain = prefixes.get(prefix);
			if (domain == null) {
				errors.add("Unclassified: " + path);
				continue;
			}
			unused.remove(prefix);
			counts.merge(domain.id, 1, Integer::sum);
			report.add(String.join("\t", domain.id, domain.owner, domain.state, path));
		}
		if (!unused.isEmpty()) errors.add("Unused paths: " + unused);
		for (var project : PROJECTS) {
			if (project.equals("Lobecorp")) continue;
			for (var file : sources(Path.of("..", project, "src/main/java"))) {
				var matcher = IMPORT.matcher(Files.readString(file));
				while (matcher.find()) {
					var reference = matcher.group(1);
					while (!packages.containsKey(reference) && reference.contains(".")) reference = reference.substring(0, reference.lastIndexOf('.'));
					var owner = packages.get(reference);
					if (!project.equals(owner) && !("SeedOfLight".equals(owner) && reference.startsWith("org.unitego.seedoflight.api."))) {
						errors.add(file + " -> " + matcher.group(1));
					}
				}
			}
		}
		var output = Files.createDirectories(Path.of("build/migration-audit")).resolve("sources.tsv");
		Files.write(output, report);
		System.out.println((report.size() - 1) + " files in " + counts.size() + " domains: " + output);
		System.out.println(counts);
	}
}
