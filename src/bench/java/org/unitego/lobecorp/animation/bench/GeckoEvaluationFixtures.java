package org.unitego.lobecorp.animation.bench;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.unitego.seedoflight.api.animation.pose.ILcAnimationQueries;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.seedoflight.api.transform.LcTransform;

public class GeckoEvaluationFixtures {
	public static final String ID = "lobecorp.gecko-evaluation";
	public static final Gson JSON = new Gson();
	public static final double TOLERANCE = 0.00001;
	public static final Map<String, Double> PARAMETERS = Map.of("query.bench_value", 2.25, "query.controller_speed", 1.0,
			"query.head_x_rotation", 15.0, "query.head_y_rotation", -25.0);

	public static Path root() {
		var path = Path.of("").toAbsolutePath();
		while (path != null && !Files.isRegularFile(path.resolve("build.gradle.kts"))) {
			path = path.getParent();
		}
		if (path == null) {
			throw new IllegalStateException("Project root unavailable");
		}
		return path;
	}

	public static Path evidence(String name) {
		return root().resolve("build/gecko-evaluation/" + name);
	}

	public static List<Fixture> load() throws IOException {
		var result = new ArrayList<Fixture>();
		add(result, "entity/player/player", "entity/player/life_for_a_daredevil");
		add(result, "entity/player/player", "entity/player/solemn_lament");
		add(result, "entity/player/player", "entity/player/love_and_hate");
		add(result, "entity/player/player", "entity/player/magic_bullet");
		add(result, "entity/player/player", "entity/player/suspended_bell_player");
		add(result, "entity/player/player", "entity/player/canned_enkephalin");
		add(result, "entity/the_queen_of_hatred", "entity/the_queen_of_hatred", "idle", "walk", "aim", "aim2");
		String model = """
				{"format_version":"1.12.0","minecraft:geometry":[{"description":{"identifier":"geometry.probe",
				"texture_width":16,"texture_height":16},"bones":[
				{"name":"root","pivot":[0,0,0]},
				{"name":"arm","parent":"root","pivot":[-5,22,0],"rotation":[10,20,30],
				"locators":{"tip":{"offset":[-6,14,-2],"rotation":[0,-52.5,0]}}}]}]}
				""";
		String animation = """
				{"format_version":"1.8.0","animations":{
				"linear":{"animation_length":1,"bones":{"arm":{"rotation":{"0":[0,0,0],"1":[90,180,360]},
				"position":{"0":[0,0,0],"1":[16,8,-4]},"scale":{"0":[1,1,1],"1":[0,2,1]}}}},
				"curve":{"animation_length":1,"bones":{"arm":{"rotation":{
				"0":{"post":[0,0,0],"lerp_mode":"catmullrom"},
				"0.25":{"pre":[20,40,60],"post":[40,80,120],"lerp_mode":"catmullrom"},
				"0.75":{"post":[-30,360,720],"lerp_mode":"catmullrom"},"1":[0,720,1080]}}}},
				"query":{"animation_length":1,"bones":{"root":{"position":["query.bench_value","query.anim_time * 16",0]},
				"arm":{"rotation":[0,"query.head_y_rotation",0]}}},
				"late":{"animation_length":1,"bones":{"arm":{"position":{"0.25":[1,2,3],"0.75":[4,5,6]}}}},
				"loop":{"loop":true,"animation_length":1,"bones":{"arm":{"rotation":{"0":[0,0,0],"1":[0,720,0]}}}},
				"hold":{"loop":"hold_on_last_frame","animation_length":1,"bones":{"arm":{"rotation":{"0":[0,0,0],"1":[0,0,-917.212]}}}},
				"short":{"animation_length":0.5,"bones":{"arm":{"position":{"0":[0,0,0],"1":[16,0,0]}}}}
				}}
				""";
		append(result, "probe", model, animation, List.of());
		return List.copyOf(result);
	}

	private static void add(List<Fixture> target, String model, String animation, String... clips) throws IOException {
		var base = root().resolve("src/main/resources/data/lobecorp/geckolib");
		append(target, animation, Files.readString(base.resolve("models/" + model + ".geo.json")),
				Files.readString(base.resolve("animations/" + animation + ".animation.json")), List.of(clips));
	}

	private static void append(List<Fixture> target, String name, String model, String animation, List<String> filter) {
		var clips = JsonParser.parseString(animation).getAsJsonObject().getAsJsonObject("animations");
		for (var entry : clips.entrySet()) {
			if (!filter.isEmpty() && !filter.contains(entry.getKey())) {
				continue;
			}
			var clip = entry.getValue().getAsJsonObject();
			double length = clip.has("animation_length") ? clip.get("animation_length").getAsDouble() : 1;
			var times = new TreeSet<Double>(List.of(0.0, .00001, .024, .025, .049, .05, .051,
					.125, .24999, .25, .25001, .49999, .5, .50001, .75,
					Math.max(0, length - .00001), length, length + .00001, length * 2 + .025));
			for (int index = 1; index < 12; index++) {
				times.add(length * index / 12);
			}
			target.add(new Fixture(name + "/" + entry.getKey(), model, animation, entry.getKey(), List.copyOf(times)));
		}
	}

	public static ILcAnimationQueries queries(double time) {
		var variables = new LinkedHashMap<>(PARAMETERS);
		variables.put("query.anim_time", time);
		return new ILcAnimationQueries() {
			@Override
			public double get(String name) {
				var value = variables.get(name);
				if (value == null) {
					throw new IllegalArgumentException("Missing probe query: " + name);
				}
				return value;
			}

			@Override
			public void set(String name, double value) {
				variables.put(name, value);
			}
		};
	}

	public static LcSkeletalPose pose(Map<String, double[]> samples) {
		var bones = new LinkedHashMap<String, LcTransform>();
		var angles = new LinkedHashMap<String, Vec3>();
		samples.forEach((name, value) -> {
			var rotation = new Vec3(-value[3], value[4], -value[5]);
			angles.put(name, rotation);
			bones.put(name, new LcTransform(new Vec3(value[0], value[1], -value[2]).scale(1.0 / 16),
					new Quaternionf().rotationZYX((float) rotation.z, (float) rotation.y, (float) rotation.x),
					new Vec3(value[6], value[7], value[8])));
		});
		return new LcSkeletalPose(bones, angles);
	}

	public static Map<String, double[]> flatten(LcSkeletalPose pose, LcSkeleton skeleton) {
		var output = new LinkedHashMap<String, double[]>();
		pose.bones().forEach((name, transform) -> {
			var position = transform.position();
			var rotation = pose.rotationAngles(name);
			var scale = transform.scale();
			output.put("pose/" + name, new double[]{position.x, position.y, position.z, rotation.x, rotation.y,
					rotation.z, scale.x, scale.y, scale.z});
		});
		for (var bone : skeleton.bones().values()) {
			output.put("bone/" + bone.name(), skeleton.boneTransform(pose, bone.name(), LcTransform.identity())
					.matrix().get(new double[16]));
			for (var locator : bone.locators().keySet()) {
				output.put("locator/" + bone.name() + "/" + locator,
						skeleton.locatorTransform(pose, bone.name(), locator, LcTransform.identity()).matrix().get(new double[16]));
			}
		}
		return output;
	}

	public static double error(Map<String, double[]> expected, Map<String, double[]> actual) {
		if (!expected.keySet().equals(actual.keySet())) {
			return Double.MAX_VALUE;
		}
		double maximum = 0;
		for (var entry : expected.entrySet()) {
			var other = actual.get(entry.getKey());
			for (int index = 0; index < entry.getValue().length; index++) {
				double difference = Math.abs(entry.getValue()[index] - other[index]);
				if (!Double.isFinite(difference)) {
					return Double.MAX_VALUE;
				}
				maximum = Math.max(maximum, difference);
			}
		}
		return maximum;
	}

	public static void save(String name, Object report) throws IOException {
		Files.createDirectories(evidence(name).getParent());
		Files.writeString(evidence(name), JSON.toJson(report));
	}

	public record Fixture(String id, String model, String animation, String clip, List<Double> times) {
	}

	public record Sample(String fixture, double time, String method, Map<String, double[]> pose) {
	}

	public record ServerReport(String distribution, Map<String, String> capabilities, List<Fixture> fixtures,
	                           List<Sample> samples) {
	}
}
