package org.unitego.lobecorp.animation.behavior;

import java.util.Objects;
import java.util.Set;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.unitego.lobecorp.animation.definition.ILcAnimationBehavior;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.transform.LcTransform;

public class LcBonePitchBehavior implements ILcAnimationBehavior {
	private final String bone;
	private final String pitchQuery;
	private final Set<String> ownedBones;

	public LcBonePitchBehavior(String bone, String pitchQuery) {
		this.bone = Objects.requireNonNull(bone);
		this.pitchQuery = Objects.requireNonNull(pitchQuery);
		ownedBones = Set.of(bone);
	}

	/// 先绕实体本地 X 轴俯仰，再叠加资源姿态，防止侧身后沿倾斜轴偏转。
	public static LcSkeletalPose applyPitch(LcSkeletalPose pose, String bone, float pitchDegrees) {
		var transform = pose.get(bone);
		var rotation = new Quaternionf().rotationX(pitchDegrees * Mth.DEG_TO_RAD)
				.mul(transform.rotation());
		return pose.withBone(bone, new LcTransform(transform.position(), rotation, transform.scale()));
	}

	@Override
	public Set<String> ownedBones() {
		return ownedBones;
	}

	@Override
	public LcSkeletalPose modifyPose(LcAnimationContext context, LcSkeletalPose pose) {
		return applyPitch(pose, bone, (float) context.get(pitchQuery));
	}
}
