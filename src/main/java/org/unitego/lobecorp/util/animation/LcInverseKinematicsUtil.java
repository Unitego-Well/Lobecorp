package org.unitego.lobecorp.util.animation;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.attachment.LcTransform;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/// 基于当前 ZYX 骨骼姿态的纯 CCD 求解；只修改关节旋转，不改变骨骼位置或缩放。
public class LcInverseKinematicsUtil {
	private static final int MAXIMUM_ITERATIONS = 6;
	private static final double POSITION_TOLERANCE = 0.005;
	private static final double POSITION_EPSILON = 1.0E-8;
	private static final double MATRIX_EPSILON = 1.0E-12;
	private static final double TWO_PI = Math.PI * 2;

	/// 让链末端局部偏移到达模型空间目标；不可达时保留最接近姿态。
	///
	/// @param skeleton  当前资源骨架
	/// @param pose      基础姿态
	/// @param chain     从链根到末端的骨骼名
	/// @param endOffset 末端骨骼枢轴到求解点的局部偏移，单位为格
	/// @param target    模型空间目标点
	/// @param weight    结果权重，0 返回基础姿态，1 返回完整求解姿态
	public static LcSkeletalPose solve(LcSkeleton skeleton, LcSkeletalPose pose, List<String> chain,
	                                   Vec3 endOffset, Vec3 target, double weight) {
		if (skeleton == null || pose == null || chain == null || chain.isEmpty()
				|| endOffset == null || target == null || !finite(endOffset) || !finite(target)
				|| !Double.isFinite(weight)) {
			return pose;
		}

		double clampedWeight = Math.clamp(weight, 0, 1);
		if (clampedWeight <= 0) {
			return pose;
		}

		var validChain = new ArrayList<String>();
		for (var bone : new LinkedHashSet<>(chain)) {
			if (bone != null && skeleton.bones().containsKey(bone)) {
				validChain.add(bone);
			}
		}
		if (validChain.isEmpty()) {
			return pose;
		}

		var result = pose;
		var best = pose;
		var endBone = validChain.getLast();
		double bestDistance = endPosition(skeleton, result, endBone, endOffset).distanceToSqr(target);
		for (int iteration = 0; iteration < MAXIMUM_ITERATIONS; iteration++) {
			boolean improved = false;
			for (int index = validChain.size() - 1; index >= 0; index--) {
				String bone = validChain.get(index);
				var definition = skeleton.bones().get(bone);
				var end = endPosition(skeleton, result, endBone, endOffset);
				var matrix = skeleton.boneMatrix(result, bone, LcTransform.identity());
				double determinant = matrix.determinant();
				if (!Double.isFinite(determinant) || Math.abs(determinant) < MATRIX_EPSILON) {
					continue;
				}

				var inverse = new Matrix4d(matrix).invert();
				var localEnd = inverse.transformPosition(new Vector3d(end.x, end.y, end.z));
				var localTarget = inverse.transformPosition(new Vector3d(target.x, target.y, target.z));
				var scale = result.get(bone).scale();
				var from = new Vector3d(localEnd.x * scale.x, localEnd.y * scale.y, localEnd.z * scale.z);
				var to = new Vector3d(localTarget.x * scale.x, localTarget.y * scale.y, localTarget.z * scale.z);
				if (!finite(from) || !finite(to)
						|| from.lengthSquared() < POSITION_EPSILON || to.lengthSquared() < POSITION_EPSILON) {
					continue;
				}

				var correction = new Quaternionf().rotationTo(
						new Vector3f((float) from.x, (float) from.y, (float) from.z),
						new Vector3f((float) to.x, (float) to.y, (float) to.z));
				var total = totalRotation(definition, result.rotationAngles(bone));
				var solved = total.mul(correction);
				var reference = definition.rotation().add(result.rotationAngles(bone));
				result = result.withEulerRotation(bone, deltaEuler(euler(solved), reference, definition.rotation()));
				improved = true;
			}

			double distance = endPosition(skeleton, result, endBone, endOffset).distanceToSqr(target);
			if (distance + POSITION_EPSILON < bestDistance) {
				best = result;
				bestDistance = distance;
			} else if (distance > bestDistance + POSITION_EPSILON) {
				result = best;
				break;
			}

			if (!improved || distance <= POSITION_TOLERANCE * POSITION_TOLERANCE) {
				break;
			}
		}

		return blend(skeleton, pose, best, validChain, clampedWeight);
	}

	private static LcSkeletalPose blend(LcSkeleton skeleton, LcSkeletalPose base, LcSkeletalPose solved,
	                                    List<String> chain, double weight) {
		if (weight >= 1 || solved == base) {
			return solved;
		}

		var result = base;
		for (var bone : chain) {
			var definition = skeleton.bones().get(bone);
			var bind = definition.rotation();
			var baseDelta = base.rotationAngles(bone);
			var solvedDelta = solved.rotationAngles(bone);
			var baseTotal = totalRotation(definition, baseDelta);
			var solvedTotal = totalRotation(definition, solvedDelta);
			var blended = new Quaternionf(baseTotal).slerp(solvedTotal, (float) weight);
			result = result.withEulerRotation(bone,
					deltaEuler(euler(blended), bind.add(baseDelta), bind));
		}
		return result;
	}

	private static Vec3 endPosition(LcSkeleton skeleton, LcSkeletalPose pose, String bone, Vec3 offset) {
		var point = skeleton.boneMatrix(pose, bone, LcTransform.identity())
				.transformPosition(new Vector3d(offset.x, offset.y, offset.z));
		return new Vec3(point.x, point.y, point.z);
	}

	private static Quaternionf totalRotation(LcSkeleton.Bone bone, Vec3 delta) {
		var total = bone.rotation().add(delta);
		return new Quaternionf().rotationZYX((float) total.z, (float) total.y, (float) total.x);
	}

	private static Vec3 euler(Quaternionf rotation) {
		var angles = rotation.getEulerAnglesZYX(new Vector3f());
		return new Vec3(angles.x, angles.y, angles.z);
	}

	private static Vec3 deltaEuler(Vec3 solvedTotal, Vec3 referenceTotal, Vec3 bind) {
		return new Vec3(nearest(solvedTotal.x, referenceTotal.x) - bind.x,
				nearest(solvedTotal.y, referenceTotal.y) - bind.y,
				nearest(solvedTotal.z, referenceTotal.z) - bind.z);
	}

	private static double nearest(double angle, double reference) {
		return angle + Math.round((reference - angle) / TWO_PI) * TWO_PI;
	}

	private static boolean finite(Vec3 value) {
		return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
	}

	private static boolean finite(Vector3d value) {
		return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
	}
}
