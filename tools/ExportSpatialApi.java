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
			"api.client.render.volume", "volume", "util.client.render.volume", "volume.util", "attachment", "transform",
			"animation.pose", "animation.pose", "animation.player", "animation.player",
			"animation.adapter.geckolib", "animation.adapter.geckolib", "animation.resource", "animation.resource",
			"world.hitbox.geometry", "hitbox");
	private static final Map<String, List<String>> SELECTED = Map.of(
			"attachment", List.of("LcTransform.java"), "animation.player", List.of("LcPlayerRig.java", "LcPlayerItemTransform.java"),
			"animation.resource", List.of("LcAnimationMirror.java"));

	private static String relocate(String name, String text) {
		if (name.equals("HitboxGeometry.java")) {
			text = text.replace("\r\n", "\n").replace("import " + OLD + "world.hitbox.HitboxInstance;\n", "")
					.replace("\tpublic static boolean intersects(HitboxInstance instance, AABB bounds) {\n\t\treturn intersects(Pose.of(instance), bounds);\n\t}\n\n", "")
					.replace("\tpublic static AABB boundingBox(HitboxInstance instance) {\n\t\treturn boundingBox(Pose.of(instance));\n\t}\n\n", "")
					.replace("\t\tpublic static Pose of(HitboxInstance instance) {\n\t\t\treturn new Pose(instance.size(), instance.position(), instance.rotation());\n\t\t}\n", "");
			if (text.contains("HitboxInstance")) throw new IllegalStateException("Hitbox instance adapters changed");
		}
		if (name.equals("LcPlayerRig.java")) {
			text = text.replace("import " + OLD + "Lobecorp;", "")
					.replace("Lobecorp.id(\"entity/player/player\")", "Identifier.parse(\"lobecorp:entity/player/player\")");
		}
		if (name.equals("LcAnimationClip.java")) {
			text = text.replace("import " + OLD + "animation.player.LcPlayerAnimationPolicy.Channel;", "")
					.replace("public class LcAnimationClip {", "public class LcAnimationClip {\n\tpublic enum Channel { TRANSLATION, ROTATION, SCALE }\n");
		}
		for (var replacement : PACKAGES.entrySet()) {
			text = text.replace(OLD + replacement.getKey(), LIB + replacement.getValue());
		}
		if (text.contains(OLD) || text.contains("LcPlayerAnimationPolicy")) {
			throw new IllegalStateException("Unexpected host dependency in " + name);
		}
		return text;
	}

	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected a new export directory");
		var output = Files.createDirectory(Path.of(args[0]));
		for (var entry : PACKAGES.entrySet()) {
			var source = ROOT.resolve((OLD + entry.getKey()).replace('.', '/'));
			var destination = Files.createDirectories(output.resolve((LIB + entry.getValue()).replace('.', '/')));
			try (var files = Files.list(source)) {
				var names = SELECTED.get(entry.getKey());
				if (names == null) names = files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".java")).sorted().toList();
				for (var name : names) {
					Files.writeString(destination.resolve(name), relocate(name, Files.readString(source.resolve(name))));
				}
			}
		}
	}
}
