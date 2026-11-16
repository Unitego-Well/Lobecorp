package org.unitego.lobecorp.world.virtualentity.curio;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.pose.LcAnimationClip;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ComprehensionBackModel {
	private static @Nullable ComprehensionBackModel cached;
	private final LcAnimationContent content;
	private final Map<String, LcAnimationClip> clips;
	private final Map<ComprehensionTentacle, List<Collider>> colliders = new EnumMap<>(ComprehensionTentacle.class);

	private ComprehensionBackModel(LcAnimationContent content) {
		this.content = content;
		clips = LcAnimationClip.parseAll(content.animationJson()).clips();
		var geometry = JsonParser.parseString(content.modelJson()).getAsJsonObject()
				.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		for (var tentacle : ComprehensionTentacle.values()) {
			var result = new ArrayList<Collider>();
			for (var entry : geometry.getAsJsonArray("bones")) {
				var bone = entry.getAsJsonObject();
				String name = bone.get("name").getAsString();
				if (!tentacle.bones().contains(name) || !bone.has("cubes")) {
					continue;
				}

				var pivot = vector(bone.getAsJsonArray("pivot"));
				for (var cube : bone.getAsJsonArray("cubes")) {
					result.add(collider(name, pivot, cube.getAsJsonObject()));
				}
			}
			colliders.put(tentacle, List.copyOf(result));
		}
	}

	public static synchronized ComprehensionBackModel of(LcAnimationContent content) {
		if (cached == null || !cached.content.equals(content)) {
			cached = new ComprehensionBackModel(content);
		}
		return cached;
	}

	private static Vec3 vector(@Nullable JsonArray array) {
		return array == null ? Vec3.ZERO
				: new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
	}

	private static Vec3 position(Vec3 vector) {
		return new Vec3(vector.x, vector.y, -vector.z).scale(1.0 / 16);
	}

	private static Collider collider(String bone, Vec3 bonePivot, JsonObject cube) {
		var size = vector(cube.getAsJsonArray("size"));
		var center = position(vector(cube.getAsJsonArray("origin")).add(size.scale(.5)));
		var pivot = position(cube.has("pivot") ? vector(cube.getAsJsonArray("pivot")) : bonePivot);
		var angles = vector(cube.getAsJsonArray("rotation"));
		var rotation = new Quaternionf().rotationZYX((float) -Math.toRadians(angles.z),
				(float) -Math.toRadians(angles.y), (float) Math.toRadians(angles.x));
		var rotated = rotation.transform(new Vector3f((float) (center.x - pivot.x),
				(float) (center.y - pivot.y), (float) (center.z - pivot.z)));
		var offset = pivot.add(rotated.x, rotated.y, rotated.z).subtract(position(bonePivot));
		double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() * 2 : 0;
		return new Collider(bone, new BoxSize((size.x + inflate) / 16, (size.y + inflate) / 16,
				(size.z + inflate) / 16), new LcTransform(offset, rotation, new Vec3(1, 1, 1)));
	}

	public LcAnimationClip clip(ComprehensionTentacle tentacle) {
		return clips.get(tentacle.clip());
	}

	public List<Collider> colliders(ComprehensionTentacle tentacle) {
		return colliders.get(tentacle);
	}

	public record Collider(String bone, BoxSize size, LcTransform offset) {
	}
}
