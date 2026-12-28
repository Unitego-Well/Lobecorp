package org.unitego.lobecorp.util.photon.compat;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceInspection;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceInventory;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceLimits;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceReader;
import org.unitego.lobecorp.generator.SourceTree;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class PhotonResourceBaselineTest {
	private static final String PACK_FIXTURES = "src/test/resources/fxpacks";
	private static final List<Input> INPUTS = List.of(
			new Input("source_assets", "src/main/resources/assets", true),
			new Input("source_packs", PACK_FIXTURES, true),
			new Input("development_assets", "run/client/ldlib2/assets", false),
			new Input("development_packs", "run/client/photon/fxpacks", false),
			new Input("pack_cache", "run/client/photon/fxpack_cache", false),
			new Input("editor_state", "run/client/ldlib2/editor_layouts", false));

	@Test
	public void inventoriesCurrentSourceContainersWithoutRewriting() throws Exception {
		var root = SourceTree.resolve(Path.of(""));
		var folders = List.of("src/main/resources/assets/lobecorp/fx",
				"src/main/resources/assets/lobecorp/models/photon", PACK_FIXTURES);
		var sources = new ArrayList<Source>();
		int packageEntries = 0;

		for (var folder : folders) {
			try (var paths = Files.walk(root.resolve(folder))) {
				for (var path : paths.filter(Files::isRegularFile).sorted().toList()) {
					var original = Files.readAllBytes(path);
					var document = PhotonResourceReader.read(path);
					var report = PhotonResourceInspection.inspect(document);
					assertArrayEquals(original, document.bytes(), path.toString());
					assertArrayEquals(original, Files.readAllBytes(path), path.toString());
					assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(original)), report.sha256());
					assertFalse(report.runtimeReady());
					packageEntries += report.entries().size();
					sources.add(new Source(root.relativize(path).toString().replace('\\', '/'), report.kind().name(),
							report.sha256(), report.sourceBytes(), report.entries().size()));
				}
			}
		}

		assertTrue(sources.stream().anyMatch(source -> source.path().endsWith("counterattack.lcmodel.json")));
		assertTrue(sources.stream().anyMatch(source -> source.path().endsWith("spacetime_rift.fxproj")));
		assertTrue(packageEntries > 0);
		System.out.println("R0_SOURCE_BASELINE=" + new Gson().toJson(sources));
	}

	@Test
	public void inventoriesCounterattackModelAndArchivedEffectMorphs() throws Exception {
		var root = SourceTree.resolve(Path.of("src/main/resources/assets/lobecorp"));
		var model = PhotonResourceInspection.inspect(PhotonResourceReader.read(
				root.resolve("models/photon/the_queen_of_hatred/counterattack.lcmodel.json"))).models().getFirst();
		assertEquals(242, model.vertices());
		assertEquals(128, model.faces());
		assertEquals(2, model.parts());
		assertEquals(3, model.materials());

		for (var name : List.of("light_ball", "queen_star_beam")) {
			var report = PhotonResourceInspection.inspect(PhotonResourceReader.read(
					SourceTree.resolve(Path.of(PACK_FIXTURES, name + ".fxpack"))));
			assertTrue(report.entries().stream().anyMatch(entry -> entry.models().stream().anyMatch(value -> value.morphs() > 0)), name);
		}
	}

	private static List<Input> inputs() {
		return INPUTS;
	}

	@ParameterizedTest
	@MethodSource("inputs")
	void recordsCompleteSourceAndPackageEntries(Input input) throws IOException {
		var inventory = input.scan(SourceTree.resolve(Path.of("")));
		if (inventory.isEmpty()) {
			System.out.println("R0_ROOT_ABSENT=" + input.name());
			return;
		}

		var manifest = inventory.get();
		assertTrue(manifest.failures().isEmpty(), manifest.failures().toString());
		if (input.required()) {
			assertFalse(manifest.sources().isEmpty(), input.directory());
		}
		var entries = new ArrayList<Entry>();

		for (var item : manifest.sources()) {
			flatten(item.path(), item.report().origin(), item.report(), entries);
		}

		System.out.println("R0_ROOT_BASELINE=" + new Gson().toJson(new RootManifest(input.name(), input.directory(), entries)));
	}

	@Test
	void cleanCheckoutRequiresOnlyRepositoryInputs(@TempDir Path checkout) throws IOException {
		for (var input : INPUTS) {
			var result = input.scan(checkout);
			if (input.name().equals("source_assets") || input.name().equals("source_packs")) {
				assertEquals(1, result.orElseThrow().failures().size());
			} else {
				assertTrue(result.isEmpty(), input.name());
			}
		}
		assertTrue(Files.notExists(checkout.resolve("run")));
	}

	@Test
	void existingClientRootsReportInvalidPathsAndBrokenResources(@TempDir Path checkout) throws IOException {
		for (var input : INPUTS) {
			if (input.required()) continue;

			var directory = checkout.resolve(input.directory());
			Files.createDirectories(directory.getParent());
			Files.createFile(directory);
			assertEquals(1, input.scan(checkout).orElseThrow().failures().size());
			Files.delete(directory);
			Files.createDirectory(directory);
			Files.writeString(directory.resolve("valid.json"), "{}");
			Files.writeString(directory.resolve("broken.json"), "{");
			var manifest = input.scan(checkout).orElseThrow();
			assertEquals(1, manifest.sources().size());
			assertEquals(1, manifest.failures().size());
			assertEquals("broken.json", manifest.failures().getFirst().path());
		}
	}

	private static void flatten(String source, String root, PhotonResourceInspection.Report report, List<Entry> entries) {
		entries.add(new Entry(source, report.origin().equals(root) ? "" : report.origin().substring(root.length() + 2),
				report.kind().name(), report.sha256(), report.sourceBytes()));

		for (var child : report.entries()) {
			flatten(source, root, child, entries);
		}
	}

	private record Input(String name, String directory, boolean required) {
		private Optional<PhotonResourceInventory.Manifest> scan(Path project) throws IOException {
			var path = project.resolve(directory);
			// 客户端首次运行前可能没有本地目录。链接、非目录或无法确认存在性的路径仍交给严格扫描。
			if (!required && Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) return Optional.empty();

			var root = new PhotonResourceInventory.Root(name, path);
			return Optional.of(PhotonResourceInventory.scan(List.of(root), PhotonResourceLimits.DEFAULT));
		}
	}

	public record Source(String path, String kind, String sha256, long bytes, int entries) {
	}

	public record Entry(String source, String entry, String kind, String sha256, long bytes) {
	}

	public record RootManifest(String root, String directory, List<Entry> entries) {
	}
}
