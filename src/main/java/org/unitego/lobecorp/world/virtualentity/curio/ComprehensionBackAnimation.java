package org.unitego.lobecorp.world.virtualentity.curio;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.definition.ILcAnimationBehavior;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.LcTransform;

import java.util.LinkedHashMap;
import java.util.Set;

public class ComprehensionBackAnimation implements ILcAnimationBehavior {
	public static final String LEFT = "v.comprehension_left";
	private @Nullable ComprehensionBackModel model;

	@Override
	public @Nullable Set<String> ownedBones() {
		return null;
	}

	@Override
	public void onStart(LcAnimationInstance instance) {
		model = ComprehensionBackModel.of(instance.snapshot().content());
	}

	@Override
	public LcSkeletalPose modifyPose(LcAnimationContext context, LcSkeletalPose pose) {
		var bones = new LinkedHashMap<>(pose.bones());
		var rotations = new LinkedHashMap<>(pose.eulerRotations());
		var parameters = context.parameters();
		boolean left = context.get(LEFT) > 0;
		for (var tentacle : ComprehensionTentacle.values()) {
			if (tentacle.left() != left) {
				var root = pose.get(tentacle.root());
				bones.put(tentacle.root(), new LcTransform(root.position(), root.rotation(), Vec3.ZERO));
				continue;
			}

			double start = parameters.getOrDefault(tentacle.started(), -1.0);
			double time = context.animationTime() - start;
			var clip = model == null ? null : model.clip(tentacle);
			if (start < 0 || time < 0 || clip == null || time >= clip.durationSeconds()) {
				continue;
			}

			var attack = clip.sample(time, context);
			double weight = Math.min(1, Math.min(time, clip.durationSeconds() - time) / .1);
			for (var name : tentacle.bones()) {
				var blended = pose.get(name).interpolate(attack.get(name), weight);
				var angles = pose.rotationAngles(name).lerp(attack.rotationAngles(name), weight);
				bones.put(name, new LcTransform(blended.position(), new Quaternionf().rotationZYX(
						(float) angles.z, (float) angles.y, (float) angles.x), blended.scale()));
				rotations.put(name, angles);
			}
			var aim = tentacle.aim();
			var correction = new Quaternionf((float) context.get(aim.get(0)), (float) context.get(aim.get(1)),
					(float) context.get(aim.get(2)), parameters.getOrDefault(aim.get(3), 1.0).floatValue());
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
