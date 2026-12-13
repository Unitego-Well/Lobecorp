import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ExportHordeApi {
	private static final String HOST = "org.unitego.lobecorp";
	private static final String LIB = "org.unitego.seedoflight.api";
	private static final String CLIENT = "client.horde";
	private static final Path SOURCE = Path.of("src/main/java/org/unitego/lobecorp");
	private static final List<String> CLIENT_FILES = List.of("HordeCardFacing", "HordeDataTexture", "HordePoseCache",
			"HordeRenderClock", "HordeSplitState", "HordeTide", "HordeVertexLayout", "HordeMeshCache", "HordeMeshReduction");
	private static final List<String> TESTS = List.of("HordeSplitMergeTest", "HordeSplitPreparationTest", "HordeSplitTransitionTest");

	private static String read(Path directory, String name) throws IOException {
		return Files.readString(directory.resolve(name + ".java")).replace("\r\n", "\n");
	}

	private static String regionBox() throws IOException {
		var source = read(SOURCE.resolve("client/horde"), "HordeClient");
		var start = source.indexOf("\tpublic record RegionBox(");
		var end = source.indexOf("\n\t}\n", start);
		if (start < 0 || end < 0) throw new IllegalStateException("Missing HordeClient.RegionBox");
		var constants = source.lines().filter(line -> line.startsWith("\tprivate static final double VISUAL_GAP_SCALE = ")
				|| line.startsWith("\tprivate static final double MIN_VISUAL_CLEARANCE = ")).toList();
		if (constants.size() != 2) throw new IllegalStateException("Missing clearance parameters");
		return "package " + LIB + ".client.horde;\n\nimport net.minecraft.world.phys.AABB;\nimport net.minecraft.world.phys.Vec3;\n\n"
				+ source.substring(start, end + 3).stripIndent().replaceFirst("\\{", "{\n" + String.join("\n", constants) + "\n") + "\n";
	}

	private static String meshCache(String source) {
		var start = source.indexOf("\t\t\tvar content = LcAnimationContent.of(");
		var end = source.indexOf("\t\t\tif (parsed.durationSeconds()", start);
		if (start < 0 || end < 0) throw new IllegalStateException("Unexpected HordeMeshCache animation parser");
		return (source.substring(0, start) + "\t\t\tvar parsed = LcAnimationClip.parse(animationJson, visual.runAnimation());\n" + source.substring(end))
				.replace("import " + HOST + ".animation.resource.LcAnimationContent;", "import com.geckolib.loading.definition.geometry.Geometry;")
				.replace("import " + HOST + ".client.animation.LcAnimationBoneAdapter;", "import " + LIB + ".client.GeoAssets;")
				.replace("import " + HOST + ".client.animation.LcGeckoResources;\n", "")
				.replace("import " + HOST + ".config.HordePathVariant;\n", "")
				.replace("import " + HOST + ".config.client.HordeVisualConfig;\n", "")
				.replace("import " + HOST + ".world.horde.HordeVisualDefinition;\n", "")
				.replace("HordeVisualConfig.ANIMATION_FRAMES.get()", "ANIMATION_FRAMES")
				.replace("(HordeVisualConfig.REDUCE_HIDDEN_FACES.get() && HordePathVariant.reduceHiddenFaces())", "REDUCE_HIDDEN_FACES")
				.replace("public class HordeMeshCache {", "public class HordeMeshCache {\n\tprivate static final int ANIMATION_FRAMES = 20;\n\tprivate static final boolean REDUCE_HIDDEN_FACES = true;")
				.replace("LcAnimationBoneAdapter.apply(", "GeoAssets.apply(")
				.replace("LcGeckoResources.model(\n\t\t\t\t\tLcAnimationContent.of(visual.model(), visual.animation(), modelJson, animationJson))",
						"Geometry.GSON.fromJson(modelJson, Geometry.class).bake(visual.model())");
	}

	private static void write(Path directory, String name, String source) throws IOException {
		if (name.equals("HordeMeshCache")) source = meshCache(source);
		var text = source.replace(HOST + "." + CLIENT, LIB + "." + CLIENT)
				.replace(HOST + ".world.horde", LIB + ".client.horde")
				.replace(HOST + ".animation.pose", LIB + ".animation.pose")
				.replace("import " + HOST + ".Lobecorp;", "import com.mojang.logging.LogUtils;")
				.replace("Lobecorp.LOGGER", "LogUtils.getLogger()")
				.replace(HOST + ".util.horde", LIB + ".horde")
				.replace("HordeClient.RegionBox", "RegionBox")
				.replace("update(HordeClient.ClientHorde event, double time)", "update(Map<String, RegionBox> regions, Vec3 origin, double time)")
				.replace("updateCircles(event.regions, event.origin, time)", "updateCircles(regions, origin, time)");
		if (text.contains(HOST) || text.contains("HordeClient")) throw new IllegalStateException("Host dependency in " + name);
		Files.writeString(directory.resolve(name + ".java"), text);
	}

	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected a new export directory");
		var output = Files.createDirectory(Path.of(args[0]));
		var main = output.resolve("spatial/org/unitego/seedoflight/api");
		var client = Files.createDirectories(main.resolve("client/horde"));
		var common = Files.createDirectories(main.resolve("horde"));
		var tests = Files.createDirectories(output.resolve("spatialTest/org/unitego/seedoflight/api/client/horde"));
		write(client, "RegionBox", regionBox());
		write(client, "HordeVisualDefinition", read(SOURCE.resolve("world/horde"), "HordeVisualDefinition"));
		for (var name : CLIENT_FILES) write(client, name, read(SOURCE.resolve("client/horde"), name));
		for (var name : List.of("HordeGpuPackingUtil", "HordeSamplingUtil")) write(common, name, read(SOURCE.resolve("util/horde"), name));
		for (var name : TESTS) write(tests, name, read(Path.of("src/test/java/org/unitego/lobecorp/client/horde"), name));
	}
}
