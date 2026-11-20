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
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.RotationHistory;
import org.unitego.lobecorp.client.animation.LcAnimationLodStateAccess;
import org.unitego.lobecorp.util.animation.LcRotationTransitionUtil;

import java.util.*;

/// 采样并混合动画层的骨骼姿态，保留各通道的遮罩范围。
public class LcAnimationPose {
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
		Map<String, BoneSnapshot> bones = new HashMap<>();
		Set<Channel> channels = new LinkedHashSet<>();
		BoneAnimation[] boneAnimations = animationPoint.animation().boneAnimations();

		for (BoneAnimation boneAnimation : boneAnimations) {
			String boneName = boneAnimation.boneName();
			if (!LcAnimationControllerMask.of(controller).lobecorp$isBoneInfluenced(boneName)) {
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

			bones.put(boneName, BoneSnapshot.create(bone));
			if (hasScale) {
				channels.add(new Channel(boneName, Transform.SCALE));
			}

			if (hasRotation) {
				channels.add(new Channel(boneName, Transform.ROTATION));
			}

			if (hasTranslation) {
				channels.add(new Channel(boneName, Transform.TRANSLATION));
			}
		}

		BoneSnapshots isolatedSnapshots = boneName -> Optional.ofNullable(bones.get(boneName));
		AnimationProcessor.createBoneSnapshots(sampleState, isolatedSnapshots);
		if (blendType == LcControllerBlendType.OVERRIDE) {
			for (GeoBone bone : renderPassInfo.model().topLevelBones()) {
				addOverrideChannels(bone, bones, channels);
			}
		}

		return new Pose(bones, channels);
	}

	private static void addOverrideChannels(GeoBone bone, Map<String, BoneSnapshot> bones, Set<Channel> channels) {
		bones.computeIfAbsent(bone.name(), _ -> BoneSnapshot.create(bone));
		channels.add(new Channel(bone.name(), Transform.SCALE));
		channels.add(new Channel(bone.name(), Transform.ROTATION));
		channels.add(new Channel(bone.name(), Transform.TRANSLATION));
		for (GeoBone child : bone.children()) {
			addOverrideChannels(child, bones, channels);
		}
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

		Set<Channel> channels = new LinkedHashSet<>(from.channels);
		channels.addAll(to.channels);
		Map<String, BoneSnapshot> bones = new HashMap<>();
		for (Channel channel : channels) {
			BoneSnapshot fromBone = from.bones.get(channel.boneName());
			BoneSnapshot toBone = to.bones.get(channel.boneName());
			GeoBone bone = toBone != null ? toBone.getBone() : fromBone.getBone();
			BoneSnapshot result = bones.computeIfAbsent(channel.boneName(), _ -> BoneSnapshot.create(bone));
			blendTransform(result, fromBone, from.channels.contains(channel), toBone, to.channels.contains(channel),
					channel.transform(), weight, rotationTransitionMode, rotations, channel.boneName());
		}

		return new Pose(bones, channels);
	}

	private static void blendTransform(BoneSnapshot result, BoneSnapshot from, boolean fromHasChannel,
	                                   BoneSnapshot to, boolean toHasChannel, Transform transform, double weight,
	                                   LcRotationTransitionMode rotationTransitionMode, RotationHistory rotations, String bone) {
		float fromX = fromHasChannel ? getValue(from, transform, 0) : getDefault(transform);
		float fromY = fromHasChannel ? getValue(from, transform, 1) : getDefault(transform);
		float fromZ = fromHasChannel ? getValue(from, transform, 2) : getDefault(transform);
		float toX = toHasChannel ? getValue(to, transform, 0) : getDefault(transform);
		float toY = toHasChannel ? getValue(to, transform, 1) : getDefault(transform);
		float toZ = toHasChannel ? getValue(to, transform, 2) : getDefault(transform);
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

		for (Channel channel : pose.channels) {
			if (!LcAnimationControllerMask.of(controller).lobecorp$isBoneInfluenced(channel.boneName())) {
				continue;
			}

			double effective = weight * boneWeights.getOrDefault(channel.boneName(), 1.0);
			if (effective <= 0) {
				continue;
			}
			BoneSnapshot layer = pose.bones.get(channel.boneName());
			snapshots.get(channel.boneName()).ifPresent(target ->
					mixTransform(target, layer, channel.transform(), effective, additive, rotationTransitionMode, rotations, channel.boneName())
			);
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
		TRANSLATION
	}

	private record Channel(String boneName, Transform transform) {
	}

	protected record Pose(Map<String, BoneSnapshot> bones, Set<Channel> channels) {
	}
}
