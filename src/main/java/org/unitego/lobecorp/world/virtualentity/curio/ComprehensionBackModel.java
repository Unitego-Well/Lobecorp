package org.unitego.lobecorp.world.virtualentity.curio;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.seedoflight.api.transform.LcTransform;
import org.unitego.seedoflight.api.hitbox.BoxSize;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ComprehensionBackModel {
	private static final double HITBOX_SCALE = 1.2;
	private static @Nullable ComprehensionBackModel cached;
	private final LcAnimationContent content;
	private final Map<String, LcAnimationClip> clips;
	private final LcSkeleton skeleton;
	private final Map<ComprehensionTentacle, List<Collider>> colliders = new EnumMap<>(ComprehensionTentacle.class);

	private ComprehensionBackModel(LcAnimationContent content) {
		this.content = content;
		clips = LcGeckoResources.serverAnimations(content).clips();
		skeleton = LcGeckoResources.serverSkeleton(content);
		for (var tentacle : ComprehensionTentacle.values()) {
			var result = new ArrayList<Collider>();
			for (var bone : skeleton.bones().values()) {
				if (!tentacle.hitBones().contains(bone.name())) {
					continue;
				}

				for (var cube : skeleton.cubes(bone.name())) {
					result.add(collider(bone.name(), bone.pivot(), cube));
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

	private static Vec3 position(Vec3 vector) {
		return new Vec3(vector.x, vector.y, -vector.z).scale(1.0 / 16);
	}

	private static Collider collider(String bone, Vec3 bonePivot, LcSkeleton.Cube cube) {
		var size = cube.size();
		var center = position(cube.origin().add(size.scale(.5)));
		var cubePivot = cube.pivot();
		var pivot = cubePivot == null ? bonePivot : position(cubePivot);
		var angles = cube.rotation();
		var rotation = new Quaternionf().rotationZYX((float) -Math.toRadians(angles.z),
				(float) -Math.toRadians(angles.y), (float) Math.toRadians(angles.x));
		var rotated = rotation.transform(new Vector3f((float) (center.x - pivot.x),
				(float) (center.y - pivot.y), (float) (center.z - pivot.z)));
		var offset = pivot.add(rotated.x, rotated.y, rotated.z).subtract(bonePivot);
		double inflate = cube.inflate() * 2;
		return new Collider(bone, new BoxSize((size.x + inflate) / 16 * HITBOX_SCALE,
				(size.y + inflate) / 16 * HITBOX_SCALE, (size.z + inflate) / 16 * HITBOX_SCALE),
				new LcTransform(offset, rotation, new Vec3(1, 1, 1)));
	}

	public LcAnimationClip clip(ComprehensionTentacle tentacle) {
		return clips.get(tentacle.clip());
	}

	public List<Collider> colliders(ComprehensionTentacle tentacle) {
		return colliders.get(tentacle);
	}

	public LcSkeleton skeleton() {
		return skeleton;
	}

	public @Nullable Vec3 tipOffset(ComprehensionTentacle tentacle) {
		for (var collider : colliders(tentacle)) {
			if (collider.bone().equals(tentacle.tip())) {
				return collider.offset().position();
			}
		}
		return null;
	}

	public record Collider(String bone, BoxSize size, LcTransform offset) {
	}
}
