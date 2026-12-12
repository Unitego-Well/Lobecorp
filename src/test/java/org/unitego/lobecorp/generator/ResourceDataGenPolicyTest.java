package org.unitego.lobecorp.generator;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceDataGenPolicyTest {
	private static final Set<String> FIXED_PATHS = Set.of(
			"META-INF/interfaces.json",
			"assets/minecraft/atlases/particles.json"
	);
	private static final Pattern MANUAL_ASSET = Pattern.compile(
			"(?:META-INF/)?lobecorp[^/]*\\.mixins\\.json"
					+ "|(?:assets|data)/lobecorp/geckolib/(?:models|animations)/.+\\.json"
					+ "|assets/lobecorp/models/.+\\.json"
					+ "|assets/lobecorp/shaders/core/[^/]+\\.json"
					+ "|assets/lobecorp/post_effect/.+\\.json"
	);

	@Test
	void structuredRuntimeJsonComesFromDataGen() throws IOException {
		var resources = SourceTree.resolve(Path.of("src/main/resources"));
		try (var files = Files.walk(resources)) {
			var violations = files.filter(Files::isRegularFile)
					.map(path -> resources.relativize(path).toString().replace('\\', '/'))
					.filter(path -> path.endsWith(".json"))
					.filter(path -> !allowsHandwrittenJson(path))
					.sorted().toList();
			assertTrue(violations.isEmpty(), () -> "Move handwritten runtime JSON to DataGen:\n"
					+ String.join("\n", violations));
		}
	}

	@Test
	void allowsArtAndMetadataButRejectsStructuredGameData() {
		for (var path : Set.of(
				"data/lobecorp/geckolib/models/entity/example.geo.json",
				"assets/lobecorp/geckolib/animations/entity/example.animation.json",
				"assets/lobecorp/models/item/example.json",
				"assets/lobecorp/shaders/core/example.json",
				"assets/lobecorp/post_effect/example.json",
				"assets/lobecorp/post_effect/group/example.json",
				"assets/minecraft/atlases/particles.json",
				"META-INF/lobecorp.mixins.json")) {
			assertTrue(allowsHandwrittenJson(path), path);
		}
		for (var path : Set.of(
				"data/lobecorp/recipe/anomaly_trace_carrier.json",
				"data/lobecorp/recipe/foo.json",
				"data/lobecorp/catalog/foo.json",
				"assets/lobecorp/lang/zh_cn.json",
				"assets/lobecorp/items/foo.json",
				"assets/lobecorp/blockstates/foo.json",
				"assets/minecraft/atlases/blocks.json")) {
			assertFalse(allowsHandwrittenJson(path), path);
		}
	}

	private static boolean allowsHandwrittenJson(String path) {
		return FIXED_PATHS.contains(path) || MANUAL_ASSET.matcher(path).matches();
	}
}
