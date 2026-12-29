package org.unitego.lobecorp.world.virtualentity.curio;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.ILcAnimationQueries;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.transform.LcTransform;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class ComprehensionBackAnimation {
	public static final String LEFT = "v.comprehension_left";
	public static final double HIT_START = 12.0 / 20.0;
	public static final double HIT_END = 15.0 / 20.0;

	public static LcSkeletalPose sample(LcSkeletalPose pose, double animationTime, Map<String, Double> parameters,
	                                  ILcAnimationQueries queries, Function<String, LcAnimationClip> clips) {
		var bones = new LinkedHashMap<>(pose.bones());
		var rotations = new LinkedHashMap<>(pose.eulerRotations());
		boolean left = queries.get(LEFT) > 0;
		for (var tentacle : ComprehensionTentacle.values()) {
			if (tentacle.left() != left) {
				var root = pose.get(tentacle.root());
				bones.put(tentacle.root(), new LcTransform(root.position(), root.rotation(), Vec3.ZERO));
				continue;
			}

			double start = parameters.getOrDefault(tentacle.started(), -1.0);
			double time = animationTime - start;
			if (start < 0 || time < 0) {
				continue;
			}
			var clip = clips.apply(tentacle.clip());
			if (clip == null || time >= clip.durationSeconds()) {
				continue;
			}

			var attack = clip.sample(time, queries);
			double weight = Math.min(1, Math.min(time, clip.durationSeconds() - time) / .1);
			for (var name : tentacle.bones()) {
				var blended = pose.get(name).interpolate(attack.get(name), weight);
				var angles = pose.rotationAngles(name).lerp(attack.rotationAngles(name), weight);
				bones.put(name, new LcTransform(blended.position(), new Quaternionf().rotationZYX(
						(float) angles.z, (float) angles.y, (float) angles.x), blended.scale()));
				rotations.put(name, angles);
			}
			var aim = tentacle.aim();
			var correction = new Quaternionf((float) queries.get(aim.get(0)), (float) queries.get(aim.get(1)),
					(float) queries.get(aim.get(2)), parameters.getOrDefault(aim.get(3), 1.0).floatValue());
			if (correction.lengthSquared() < 1.0E-8F) {
				correction.identity();
			} else {
				correction.normalize();
			}
			var root = bones.get(tentacle.root());
			bones.put(tentacle.root(), new LcTransform(root.position(), correction.mul(root.rotation()), root.scale()));
			rotations.remove(tentacle.root());
		}
		return new LcSkeletalPose(bones, rotations);
	}

}
