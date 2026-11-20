package org.unitego.lobecorp.client.animation.player;

import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy.Channel;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.animation.player.LcPlayerItemTransform;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.animation.LcClientAnimationResources;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime.MappedPlayback;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime.ModelHistory;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil;
import org.unitego.lobecorp.world.item.component.equipment.WeaponHeldAnimations;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.*;

/// 原链单次执行并记录明确阶段增量；每层完成自身贡献后，才按优先级叠加和过渡。
public class LcPlayerPoseBridge {
	private static final Set<ArmPose> VANILLA_ARM_POSES = Set.of(ArmPose.EMPTY, ArmPose.ITEM, ArmPose.BLOCK,
			ArmPose.BOW_AND_ARROW, ArmPose.THROW_TRIDENT, ArmPose.CROSSBOW_CHARGE, ArmPose.CROSSBOW_HOLD,
			ArmPose.SPYGLASS, ArmPose.TOOT_HORN, ArmPose.BRUSH, ArmPose.SPEAR);
	// 与锁定的 26.1.2 AnimationUtils.bobModelPart 完全一致，不重复调用可能被扩展的原生方法。
	private static final float BOB_Z_FREQUENCY = 0.09F;
	private static final float BOB_X_FREQUENCY = 0.067F;
	private static final float BOB_AMPLITUDE = 0.05F;
	private static final PartPose ITEM_NEUTRAL = LcPlayerModelPose.pose(LcTransform.identity());

	public static Scope open(PlayerModel model, AvatarRenderState state) {
		return new Scope(model, state, LcPlayerAnimationRuntime.frame(state));
	}

	public static @Nullable Scope current(HumanoidRenderState state, Object model) {
		var scope = state.getGeckolibData(LcDataTickets.PLAYER_POSE_SCOPE);
		return scope != null && scope.model == model && scope.active() ? scope : null;
	}

	public static void phase(Scope scope, Identifier source) {
		scope.endPhase();
		scope.source = source;
		scope.before = LcPlayerModelPose.capture(scope.model);
	}

	public static void operation(@Nullable Scope scope, Identifier source, Runnable operation) {
		if (scope == null) {
			operation.run();
			return;
		}

		scope.endPhase();
		var before = LcPlayerModelPose.capture(scope.model);
		operation.run();
		// 待机来源独立于 SPYGLASS 等持物条件；原生 bob 调用仍原样执行一次。
		if (!source.equals(LcPlayerAnimationSources.VANILLA_IDLE)) {
			scope.stages.add(new NativeStage(source, before, LcPlayerModelPose.capture(scope.model)));
		}
	}

	public static Identifier armSource(ArmPose pose) {
		return VANILLA_ARM_POSES.contains(pose) ? LcPlayerAnimationSources.VANILLA_ITEM : LcPlayerAnimationSources.NEO_ARM_POSE;
	}

	public static void idleSource(Scope scope, float ageInTicks) {
		scope.endPhase();
		var reference = LcPlayerModelPose.initial(scope.model);
		var values = new LinkedHashMap<>(reference.parts());
		addIdle(values, "right_arm", ageInTicks, 1);
		addIdle(values, "left_arm", ageInTicks, -1);
		scope.stages.add(new NativeStage(LcPlayerAnimationSources.VANILLA_IDLE, reference, new LcPlayerModelPose(values)));
	}

	private static void addIdle(LinkedHashMap<String, PartPose> values, String bone, float age, float direction) {
		values.computeIfPresent(bone, (_, part) -> new PartPose(part.x(), part.y(), part.z(),
				part.xRot() + direction * (Mth.sin(age * BOB_X_FREQUENCY) * BOB_AMPLITUDE), part.yRot(),
				part.zRot() + direction * (Mth.cos(age * BOB_Z_FREQUENCY) * BOB_AMPLITUDE + BOB_AMPLITUDE),
				part.xScale(), part.yScale(), part.zScale()));
	}

	public static void finish(Scope scope) {
		scope.endPhase();
		if (scope.frame == null || scope.history == null || !scope.active()) {
			return;
		}

		var history = scope.history;
		if (history.frame == scope.frame && history.displayed != null) {
			apply(scope, history.displayed);
			return;
		}

		var reference = withItems(LcPlayerModelPose.initial(scope.model));
		var lower = withItems(LcPlayerModelPose.capture(scope.model));
		var inputs = new ArrayList<LcPlayerAnimationMixer.Input>();
		var changed = new ArrayList<LcPlayerPoseFrame.Layer>();
		var playbacks = new HashMap<UUID, MappedPlayback>();
		for (var layer : scope.frame.layers()) {
			var playback = layer.frame();
			var snapshot = playback.snapshot();
			var previous = history.playbacks.get(snapshot.instanceId());
			var skeleton = LcGeckoResources.skeleton(snapshot.content());
			var mapped = mapped(reference, layer, previous, skeleton);
			var target = sources(scope, layer.policy(), mapped, reference);
			var parts = new LinkedHashMap<>(target.parts());
			var channels = new LinkedHashMap<>(layer.channels());
			addItem(layer, scope.state.rightHandItemStack, HumanoidArm.RIGHT, skeleton, parts, channels);
			addItem(layer, scope.state.leftHandItemStack, HumanoidArm.LEFT, skeleton, parts, channels);
			inputs.add(new LcPlayerAnimationMixer.Input(snapshot.instanceId(), snapshot.playbackRevision(), snapshot.stopped(),
					playback.fadeInProgress(), playback.fadeOutProgress(), new LcPlayerModelPose(parts), layer.policy(),
					channels, layer.boneWeights()));
			playbacks.put(snapshot.instanceId(), new MappedPlayback(snapshot.playbackRevision(), snapshot.stopped(), mapped));
			if (LcAnimationDebugUtil.isEnabled() && (previous == null
					|| previous.revision() != snapshot.playbackRevision() || previous.stopped() != snapshot.stopped())) {
				changed.add(layer);
			}
		}

		var result = history.mixer.mix(lower, reference, inputs, scope.frame.renderTick());
		for (var layer : changed) {
			boolean stopped = layer.frame().snapshot().stopped();
			double progress = history.mixer.progress(layer.policy().layer());
			LcAnimationDebugUtil.modelLayer(layer.frame().snapshot(), scope.model, layer.frame().timeSeconds(),
					stopped ? 1 : progress, stopped ? progress : 0, result.parts().get("right_arm"), result.parts().get("head"));
		}
		history.playbacks.clear();
		history.playbacks.putAll(playbacks);
		history.displayed = result;
		history.frame = scope.frame;
		apply(scope, result);
		if (!scope.frame.active() && !history.mixer.active()) {
			LcPlayerAnimationRuntime.releaseModel(scope.frame, scope.model);
		}
	}

	private static void apply(Scope scope, LcPlayerModelPose pose) {
		pose.apply(scope.model);
		scope.state.addGeckolibData(LcDataTickets.PLAYER_COMPOSED_POSE, pose);
	}

	private static LcPlayerModelPose withItems(LcPlayerModelPose pose) {
		var parts = new LinkedHashMap<>(pose.parts());
		parts.put(LcPlayerItemTransform.bone(HumanoidArm.RIGHT), ITEM_NEUTRAL);
		parts.put(LcPlayerItemTransform.bone(HumanoidArm.LEFT), ITEM_NEUTRAL);
		return new LcPlayerModelPose(parts);
	}

	private static void addItem(LcPlayerPoseFrame.Layer layer, ItemStack stack, HumanoidArm arm, LcSkeleton skeleton,
	                            Map<String, PartPose> parts, Map<String, Set<Channel>> channels) {
		var bone = LcPlayerItemTransform.bone(arm);
		if (channels.getOrDefault(bone, Set.of()).isEmpty() || !layer.policy().includesBone(bone)) {
			return;
		}

		var snapshot = layer.frame().snapshot();
		if (!usesWeaponTrack(stack, snapshot.definitionId(), arm)
				&& !(snapshot.visualRetirement() && snapshot.visualItemArms().contains(arm) && stack.getItem() instanceof IEgoWeapon)) {
			channels.remove(bone);
			return;
		}

		var correction = LcPlayerItemTransform.correction(skeleton, layer.pose(), bone, arm == HumanoidArm.LEFT);
		parts.put(bone, LcPlayerModelPose.pose(correction));
		channels.put(bone, Set.of(Channel.values()));
	}

	private static boolean usesWeaponTrack(ItemStack stack, Identifier definition, HumanoidArm arm) {
		if (!(stack.getItem() instanceof IEgoWeapon weapon) || !definition.getNamespace().equals(Lobecorp.NAMESPACE)) {
			return false;
		}
		var held = weapon.component(WeaponHeldAnimations.class).orElse(null);
		if (held != null && held.contains(definition)) {
			return held.animates(definition, arm);
		}
		var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (!item.getNamespace().equals(Lobecorp.NAMESPACE)) {
			return false;
		}
		String path = switch (item.getPath()) {
			case "life_for_a_daredevil_weapon" -> "life_for_a_daredevil";
			case "solemn_lament_black_weapon", "solemn_lament_white_weapon" -> "solemn_lament";
			case "in_the_name_of_love_and_hate_weapon" -> "love_and_hate";
			case "magic_bullet_weapon" -> "magic_bullet";
			default -> null;
		};
		return path != null && definition.getPath().startsWith("equipment/" + path + "/");
	}

	private static LcPlayerModelPose sources(Scope scope, LcPlayerAnimationPolicy policy, LcPlayerModelPose mapped,
	                                         LcPlayerModelPose reference) {
		var result = mapped;
		for (var stage : scope.stages) {
			double weight = policy.sourceWeight(stage.source());
			if (weight > 0) {
				result = result.applyDelta(stage.before(), stage.after(),
						(bone, channel) -> selected(policy, bone, channel) ? weight : 0);
			}
		}

		if (scope.frame == null) {
			return result;
		}
		for (var entry : scope.frame.externalSources().entrySet()) {
			double weight = policy.sourceWeight(entry.getKey());
			if (weight <= 0) {
				continue;
			}

			var values = new LinkedHashMap<>(reference.parts());
			entry.getValue().bones().forEach((name, delta) -> {
				var part = values.get(name);
				if (part != null) {
					var angles = entry.getValue().rotationAngles(name);
					values.put(name, new PartPose(part.x() + (float) (delta.position().x * 16),
							part.y() + (float) (delta.position().y * 16), part.z() + (float) (delta.position().z * 16),
							part.xRot() + (float) angles.x, part.yRot() + (float) angles.y, part.zRot() + (float) angles.z,
							part.xScale() * (float) delta.scale().x, part.yScale() * (float) delta.scale().y,
							part.zScale() * (float) delta.scale().z));
				}
			});
			result = result.applyDelta(reference, new LcPlayerModelPose(values),
					(bone, channel) -> selected(policy, bone, channel) ? weight : 0);
		}
		return result;
	}

	private static LcPlayerModelPose mapped(LcPlayerModelPose initial, LcPlayerPoseFrame.Layer layer,
	                                        @Nullable MappedPlayback previous, LcSkeleton skeleton) {
		var rig = Objects.requireNonNull(skeleton.playerRig() == null
				? LcClientAnimationResources.playerRig() : skeleton.playerRig(), "玩家骨架缺少动画映射");
		var bodyBones = rig.bodyBones();
		var modelHeight = rig.modelHeight();
		var values = new LinkedHashMap<>(initial.parts());
		var rootBind = LcPlayerModelPose.transform(initial.parts().get("root"));
		var root = skeleton.bones().containsKey("root")
				? deformation(skeleton.boneMatrix(layer.pose(), "root", LcTransform.identity()),
				skeleton.boneMatrix(LcSkeletalPose.empty(), "root", LcTransform.identity()), modelHeight)
				.mul(rootBind.matrix())
				: rootBind.matrix();
		values.put("root", LcPlayerModelPose.pose(LcTransform.fromMatrix(root)));
		var effectiveRoot = initial.blend(new LcPlayerModelPose(values),
				(bone, channel) -> selected(layer.policy(), bone, channel) ? 1.0 : 0.0,
				layer.policy().transitions().rotationTransitionMode()).parts().get("root");
		var inverseRoot = LcPlayerModelPose.transform(effectiveRoot).matrix().invert();
		for (var bone : bodyBones) {
			if (!skeleton.bones().containsKey(bone) || !initial.parts().containsKey(bone)) {
				continue;
			}

			var bind = LcPlayerModelPose.transform(initial.parts().get(bone));
			var delta = deformation(skeleton.boneMatrix(layer.pose(), bone, LcTransform.identity()),
					skeleton.boneMatrix(LcSkeletalPose.empty(), bone, LcTransform.identity()), modelHeight);
			var world = delta.mul(rootBind.matrix()).mul(bind.matrix());
			values.put(bone, LcPlayerModelPose.pose(LcTransform.fromMatrix(new Matrix4d(inverseRoot).mul(world))));
		}

		var result = new LcPlayerModelPose(values);
		if (previous != null && previous.revision() == layer.frame().snapshot().playbackRevision()) {
			result = result.unwrap(previous.mapped());
		}

		values = new LinkedHashMap<>(result.parts());
		for (var bone : skeleton.bones().keySet()) {
			if ((bone.equals("root") || bodyBones.contains(bone)) && values.containsKey(bone)
					&& directAngles(skeleton, layer.pose(), bone, layer.policy())) {
				var part = values.get(bone);
				var bind = initial.parts().get(bone);
				var angles = layer.pose().rotationAngles(bone);
				values.put(bone, new PartPose(part.x(), part.y(), part.z(),
						bind.xRot() + (float) angles.x, bind.yRot() - (float) angles.y, bind.zRot() - (float) angles.z,
						part.xScale(), part.yScale(), part.zScale()));
			}
		}
		return new LcPlayerModelPose(values);
	}

	private static boolean directAngles(LcSkeleton skeleton, LcSkeletalPose pose, String name,
	                                    LcPlayerAnimationPolicy policy) {
		var bone = skeleton.bones().get(name);
		var ownScale = pose.get(name).scale();
		if (bone.rotation().lengthSqr() != 0 || ownScale.x < 0 || ownScale.y < 0 || ownScale.z < 0) {
			return false;
		}

		for (var parent = bone.parent(); parent != null; parent = skeleton.bones().get(parent).parent()) {
			var definition = skeleton.bones().get(parent);
			var scale = pose.get(parent).scale();
			if (definition.rotation().lengthSqr() != 0 || scale.x <= 0 || scale.x != scale.y || scale.y != scale.z) {
				return false;
			}

			boolean removedRoot = parent.equals("root") && selected(policy, "root", Channel.ROTATION);
			if (!removedRoot && pose.rotationAngles(parent).lengthSqr() != 0) {
				return false;
			}
		}
		return true;
	}

	private static Matrix4d deformation(Matrix4dc animated, Matrix4dc bind, double modelHeight) {
		var basis = new Matrix4d().translation(0, modelHeight, 0).scale(1, -1, -1);
		var delta = new Matrix4d(animated).mul(new Matrix4d(bind).invert());
		return new Matrix4d(basis).mul(delta).mul(new Matrix4d(basis).invert());
	}

	private static boolean selected(LcPlayerAnimationPolicy policy, String bone, Channel channel) {
		return policy.includesBone(bone) && policy.includesChannel(channel);
	}

	private record NativeStage(Identifier source, LcPlayerModelPose before, LcPlayerModelPose after) {
	}

	public static class Scope {
		private final PlayerModel model;
		private final AvatarRenderState state;
		private final @Nullable LcPlayerPoseFrame frame;
		private final @Nullable ModelHistory history;
		private final List<NativeStage> stages = new ArrayList<>();
		private @Nullable Identifier source;
		private @Nullable LcPlayerModelPose before;

		private Scope(PlayerModel model, AvatarRenderState state, @Nullable LcPlayerPoseFrame frame) {
			this.model = model;
			this.state = state;
			this.frame = frame;
			this.history = frame == null ? null : LcPlayerAnimationRuntime.modelHistory(frame, model);
		}

		private boolean active() {
			return frame != null && (frame.active() || history != null && history.mixer.active());
		}

		public void endPhase() {
			if (source != null && before != null && active()) {
				stages.add(new NativeStage(source, before, LcPlayerModelPose.capture(model)));
			}

			source = null;
			before = null;
		}
	}
}
