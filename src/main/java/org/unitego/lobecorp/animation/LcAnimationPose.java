package org.unitego.lobecorp.animation;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.RotationHistory;
import org.unitego.lobecorp.util.animation.LcRotationTransitionUtil;

import java.util.*;

/// 采样并混合动画层的骨骼姿态，保留各通道的遮罩范围。
public class LcAnimationPose {
	private static final Transform[] TRANSFORMS = Transform.values();

	protected static Pose createPose(RenderPassInfo<?> renderPassInfo, ControllerState sourceState, AnimationController<?> controller,
	                                 LcControllerBlendType blendType) {
		return createPose(renderPassInfo, sourceState.animationPoint(), sourceState, controller, blendType);
	}

	protected static Pose createPose(RenderPassInfo<?> renderPassInfo, AnimationPoint animationPoint, ControllerState sourceState,
	                                 AnimationController<?> controller, LcControllerBlendType blendType) {
		var sampleState = new ControllerState(animationPoint, null, -1, 0, false,
				sourceState.easingOverride(), sourceState.renderState(), sourceState.queryValues());
		if ((Object) sourceState instanceof LcAnimationLodStateAccess source && (Object) sampleState instanceof LcAnimationLodStateAccess target) {
			target.lobecorp$setLodRequest(source.lobecorp$lodRequest());
		}
		var pose = new Pose();
		var mask = LcAnimationControllerMask.of(controller);
		BoneAnimation[] boneAnimations = animationPoint.animation().boneAnimations();

		for (BoneAnimation boneAnimation : boneAnimations) {
			String boneName = boneAnimation.boneName();
			if (!mask.lobecorp$isBoneInfluenced(boneName)) {
				continue;
			}

			boolean hasScale = hasKeyframes(boneAnimation.scaleKeyFrames());
			boolean hasRotation = hasKeyframes(boneAnimation.rotationKeyFrames());
			boolean hasTranslation = hasKeyframes(boneAnimation.positionKeyFrames());
			if (!hasScale && !hasRotation && !hasTranslation) {
				continue;
			}

			GeoBone bone = renderPassInfo.model().getBone(boneName).orElse(null);
			if (bone == null) {
				continue;
			}

			pose.include(bone, hasScale, hasRotation, hasTranslation);
		}

		AnimationProcessor.createBoneSnapshots(sampleState, pose);
		if (blendType == LcControllerBlendType.OVERRIDE) {
			for (GeoBone bone : renderPassInfo.model().topLevelBones()) {
				pose.includeSubtree(bone);
			}
		}

		return pose;
	}

	private static boolean hasKeyframes(KeyframeStack keyframes) {
		return keyframes.xKeyframes().length > 0 || keyframes.yKeyframes().length > 0 || keyframes.zKeyframes().length > 0;
	}

	protected static Pose blendPoses(Pose from, Pose to, double weight, LcRotationTransitionMode rotationTransitionMode,
	                                 RotationHistory rotations, double renderAge) {
		rotations.beginFrame(renderAge, rotationTransitionMode, false);
		if (from == null) {
			return to;
		}

		var result = new Pose();
		for (var entry : from.bones.entrySet()) {
			String name = entry.getKey();
			result.bones.put(name, blendBone(entry.getValue(), to.bones.get(name), weight, rotationTransitionMode, rotations));
		}

		for (var entry : to.bones.entrySet()) {
			if (!from.bones.containsKey(entry.getKey())) {
				result.bones.put(entry.getKey(), blendBone(null, entry.getValue(), weight, rotationTransitionMode, rotations));
			}
		}
		return result;
	}

	private static BonePose blendBone(@Nullable BonePose from, @Nullable BonePose to, double weight,
	                                  LcRotationTransitionMode rotationMode, RotationHistory rotations) {
		var bone = (to != null ? to : Objects.requireNonNull(from)).snapshot.getBone();
		var result = new BonePose(bone);
		for (var transform : TRANSFORMS) {
			var source = from != null && from.has(transform) ? from.snapshot : null;
			var target = to != null && to.has(transform) ? to.snapshot : null;
			if (source == null && target == null) {
				continue;
			}

			result.channels |= transform.bit;
			blendTransform(result.snapshot, source, target, transform, weight, rotationMode, rotations, bone.name());
		}
		return result;
	}

	private static void blendTransform(BoneSnapshot result, @Nullable BoneSnapshot from, @Nullable BoneSnapshot to,
	                                   Transform transform, double weight,
	                                   LcRotationTransitionMode rotationTransitionMode, RotationHistory rotations, String bone) {
		float fromX = from != null ? getValue(from, transform, 0) : getDefault(transform);
		float fromY = from != null ? getValue(from, transform, 1) : getDefault(transform);
		float fromZ = from != null ? getValue(from, transform, 2) : getDefault(transform);
		float toX = to != null ? getValue(to, transform, 0) : getDefault(transform);
		float toY = to != null ? getValue(to, transform, 1) : getDefault(transform);
		float toZ = to != null ? getValue(to, transform, 2) : getDefault(transform);
		if (transform == Transform.ROTATION && rotationTransitionMode == LcRotationTransitionMode.SHORTEST_PATH) {
			var rotation = blendRotation(rotationQuaternion(fromX, fromY, fromZ),
					rotationQuaternion(toX, toY, toZ), weight, rotations, bone);
			setRotation(result, rotation, rotations, bone,
					new Vector3f(lerp(fromX, toX, weight), lerp(fromY, toY, weight), lerp(fromZ, toZ, weight)));
			return;
		}

		setValue(result, transform, lerp(fromX, toX, weight), lerp(fromY, toY, weight), lerp(fromZ, toZ, weight));
	}

	protected static void applyPose(Pose pose, double weight, boolean additive, LcRotationTransitionMode rotationTransitionMode,
	                                AnimationController<?> controller, BoneSnapshots snapshots,
	                                RotationHistory rotations, double renderAge, Map<String, Double> boneWeights) {
		rotations.beginFrame(renderAge, rotationTransitionMode, additive);
		if (pose == null || weight <= 0) {
			return;
		}

		var mask = LcAnimationControllerMask.of(controller);
		for (var entry : pose.bones.entrySet()) {
			String name = entry.getKey();
			if (!mask.lobecorp$isBoneInfluenced(name)) {
				continue;
			}

			var boneWeight = boneWeights.get(name);
			double effective = boneWeight == null ? weight : weight * boneWeight;
			if (effective <= 0) {
				continue;
			}

			var target = snapshots.get(name).orElse(null);
			if (target == null) {
				continue;
			}
			var layer = entry.getValue();
			for (var transform : TRANSFORMS) {
				if (layer.has(transform)) {
					mixTransform(target, layer.snapshot, transform, effective, additive, rotationTransitionMode, rotations, name);
				}
			}
		}
	}

	private static void mixTransform(BoneSnapshot target, BoneSnapshot layer, Transform transform, double weight, boolean additive,
	                                 LcRotationTransitionMode rotationTransitionMode, RotationHistory rotations, String bone) {
		float targetX = getValue(target, transform, 0);
		float targetY = getValue(target, transform, 1);
		float targetZ = getValue(target, transform, 2);
		float layerX = getValue(layer, transform, 0);
		float layerY = getValue(layer, transform, 1);
		float layerZ = getValue(layer, transform, 2);

		if (additive) {
			float defaultValue = getDefault(transform);
			if (transform == Transform.ROTATION && rotationTransitionMode == LcRotationTransitionMode.SHORTEST_PATH) {
				Quaternionf targetRotation = rotationQuaternion(targetX, targetY, targetZ);
				Quaternionf additiveRotation = rotationQuaternion(layerX - defaultValue, layerY - defaultValue, layerZ - defaultValue);
				var weightedRotation = blendRotation(new Quaternionf(), additiveRotation, weight, rotations, bone);
				targetRotation.mul(weightedRotation);
				setRotation(target, targetRotation, rotations, bone,
						new Vector3f(targetX + (layerX - defaultValue) * (float) weight,
								targetY + (layerY - defaultValue) * (float) weight,
								targetZ + (layerZ - defaultValue) * (float) weight));
				return;
			}

			layerX = defaultValue + (layerX - defaultValue) * (float) weight;
			layerY = defaultValue + (layerY - defaultValue) * (float) weight;
			layerZ = defaultValue + (layerZ - defaultValue) * (float) weight;
			if (transform == Transform.SCALE) {
				setValue(target, transform, targetX * layerX, targetY * layerY, targetZ * layerZ);
			} else {
				setValue(target, transform, targetX + layerX - defaultValue, targetY + layerY - defaultValue, targetZ + layerZ - defaultValue);
			}
		} else {
			if (transform == Transform.ROTATION && rotationTransitionMode == LcRotationTransitionMode.SHORTEST_PATH) {
				var rotation = blendRotation(rotationQuaternion(targetX, targetY, targetZ),
						rotationQuaternion(layerX, layerY, layerZ), weight, rotations, bone);
				setRotation(target, rotation, rotations, bone,
						new Vector3f(lerp(targetX, layerX, weight), lerp(targetY, layerY, weight), lerp(targetZ, layerZ, weight)));
				return;
			}

			setValue(target, transform, lerp(targetX, layerX, weight), lerp(targetY, layerY, weight), lerp(targetZ, layerZ, weight));
		}
	}

	private static Quaternionf blendRotation(Quaternionf source, Quaternionf target, double weight,
	                                         RotationHistory rotations, String bone) {
		var sample = LcRotationTransitionUtil.interpolate(source, target, weight, rotations.previous(bone));
		rotations.put(bone, sample.state());
		return sample.rotation();
	}

	private static Quaternionf rotationQuaternion(float x, float y, float z) {
		return new Quaternionf().rotationZYX(z, y, x);
	}

	private static void setRotation(BoneSnapshot snapshot, Quaternionf rotation, RotationHistory rotations, String bone, Vector3f fallback) {
		var eulerAngles = rotations.angles(bone, rotation, fallback);
		snapshot.setRotation(eulerAngles.x, eulerAngles.y, eulerAngles.z);
	}

	private static float getValue(BoneSnapshot snapshot, Transform transform, int axis) {
		return switch (transform) {
			case SCALE -> switch (axis) {
				case 0 -> snapshot.getScaleX();
				case 1 -> snapshot.getScaleY();
				default -> snapshot.getScaleZ();
			};
			case ROTATION -> switch (axis) {
				case 0 -> snapshot.getRotX();
				case 1 -> snapshot.getRotY();
				default -> snapshot.getRotZ();
			};
			case TRANSLATION -> switch (axis) {
				case 0 -> snapshot.getTranslateX();
				case 1 -> snapshot.getTranslateY();
				default -> snapshot.getTranslateZ();
			};
		};
	}

	private static void setValue(BoneSnapshot snapshot, Transform transform, float x, float y, float z) {
		switch (transform) {
			case SCALE -> snapshot.setScale(x, y, z);
			case ROTATION -> snapshot.setRotation(x, y, z);
			case TRANSLATION -> snapshot.setTranslation(x, y, z);
		}
	}

	private static float getDefault(Transform transform) {
		return transform == Transform.SCALE ? 1 : 0;
	}

	private static float lerp(float from, float to, double weight) {
		return (float) (from + (to - from) * weight);
	}

	private enum Transform {
		SCALE,
		ROTATION,
		TRANSLATION;

		private final int bit = 1 << ordinal();
	}

	private static final class BonePose {
		private final BoneSnapshot snapshot;
		private int channels;

		private BonePose(GeoBone bone) {
			snapshot = BoneSnapshot.create(bone);
		}

		private boolean has(Transform transform) {
			return (channels & transform.bit) != 0;
		}
	}

	protected static final class Pose implements BoneSnapshots {
		private final Map<String, BonePose> bones = new LinkedHashMap<>();

		void include(GeoBone bone, boolean scale, boolean rotation, boolean translation) {
			var pose = bones.get(bone.name());
			if (pose == null) {
				pose = new BonePose(bone);
				bones.put(bone.name(), pose);
			}
			pose.channels |= (scale ? Transform.SCALE.bit : 0) | (rotation ? Transform.ROTATION.bit : 0)
					| (translation ? Transform.TRANSLATION.bit : 0);
		}

		void includeSubtree(GeoBone bone) {
			include(bone, true, true, true);
			for (var child : bone.children()) {
				includeSubtree(child);
			}
		}

		@Override
		public Optional<BoneSnapshot> get(String name) {
			var pose = bones.get(name);
			return pose == null ? Optional.empty() : Optional.of(pose.snapshot);
		}
	}
}
