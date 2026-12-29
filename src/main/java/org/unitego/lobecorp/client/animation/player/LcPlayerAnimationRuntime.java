package org.unitego.lobecorp.client.animation.player;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcBoneMask;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.client.animation.LcPlayerPoseSources;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.seedoflight.api.animation.player.LcPlayerItemTransform;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip.Channel;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;

/// 只在状态提取时采样；重复模型设置共享冻结帧和各实际模型的过渡起点。
public class LcPlayerAnimationRuntime {
	public static final DataTicket<LcPlayerPoseFrame> POSE_FRAME =
			DataTicket.create("lobecorp:player_pose_frame", LcPlayerPoseFrame.class);
	private static final Map<UUID, History> HISTORIES = new HashMap<>();
	private static Object modelGeneration = GeckoLibResources.getBakedModels();
	private static Object animationGeneration = GeckoLibResources.getBakedAnimations();

	/// 没有手臂策略时不构造独立玩家状态，仍按原规则清理空播放历史与资源代次。
	public static boolean firstPersonRequested(Player player, PlayerModel model) {
		refreshResources();
		if (LcClientAnimations.hasPlayerAnimation(player.getId(), true)
				|| LcClientHeldWeaponAnimations.hasFirstPersonAnimation(player.getId())) {
			return true;
		}
		var history = HISTORIES.get(player.getUUID());
		var view = history == null ? null : history.models.get(model);
		return view != null && view.mixer.firstPersonActive();
	}

	public static boolean hasFirstPersonPose(LcPlayerPoseFrame frame, PlayerModel model) {
		var view = modelHistory(frame, model);
		return view != null && view.mixer.firstPersonActive();
	}

	@SuppressWarnings("UnstableApiUsage")
	public static void prepare(Player player, AvatarRenderState state, float partialTick) {
		if (!((Object) state instanceof GeoRenderState geoState)) {
			return;
		}

		refreshResources();
		geoState.getDataMap().remove(LcDataTickets.PLAYER_COMPOSED_POSE);
		var frames = new ArrayList<>(LcClientAnimations.playerFrames(player.getId(), partialTick));
		geoState.addGeckolibData(EgoWeaponAnimationDefinitions.MOVEMENT_LEG_WEIGHT,
				LcClientHeldWeaponAnimations.movementLegWeight(player, partialTick));
		frames.addAll(LcClientHeldWeaponAnimations.frames(player.getId(), partialTick));
		frames.sort(Comparator.comparingInt((LcClientAnimations.PlayerFrame frame) ->
						PlayerAnimationLayers.weight(
								Objects.requireNonNull(frame.snapshot().playerPolicy()).layer()))
				.thenComparing(frame -> Objects.requireNonNull(frame.snapshot().playerPolicy()).layer())
				.thenComparingInt(frame -> Objects.requireNonNull(frame.snapshot().playerPolicy()).priority())
				.thenComparingLong(frame -> frame.snapshot().startedTick())
				.thenComparing(frame -> frame.snapshot().instanceId()));
		double renderTick = player.tickCount + (double) partialTick;
		var history = frames.isEmpty() ? HISTORIES.get(player.getUUID()) : HISTORIES.computeIfAbsent(player.getUUID(), _ -> new History());
		if (history != null && !history.masks.isEmpty()) {
			history.masks.keySet().retainAll(frames.stream().map(frame -> frame.snapshot().instanceId()).toList());
		}

		var layers = new ArrayList<LcPlayerPoseFrame.Layer>();
		for (var frame : frames) {
			var policy = frame.snapshot().playerPolicy();
			if (policy == null) {
				continue;
			}

			LcSkeletalPose pose;
			try {
				pose = LcPlayerAnimationSampler.sample(frame.snapshot(), frame.timeSeconds(), player, state,
						partialTick);
			} catch (RuntimeException | Error exception) {
				LcAnimationDebugUtil.sampleFailure(frame.snapshot(), frame.timeSeconds(), exception);
				if (exception instanceof Error error) {
					throw error;
				}
				continue;
			}

			var clip = LcGeckoResources.visualClip(frame.snapshot().content(), frame.snapshot().animationName());
			if (clip == null) {
				clip = LcGeckoResources.contentClip(frame.snapshot().content(), frame.snapshot().animationName());
			}
			var definition = LcAnimationDefinitions.find(frame.snapshot().definitionId());
			var channels = new LinkedHashMap<>(clip.channels());
			definition.ifPresent(value -> value.poseChannels().forEach((bone, owned) -> channels.merge(bone, owned,
					LcPlayerAnimationRuntime::unionChannels)));
			frame.snapshot().poseOverrides().bones().keySet().forEach(bone -> channels.put(bone, Set.of(Channel.values())));
			var rules = definition.map(LcAnimationDefinition::boneMasks).orElse(List.of());
			Map<String, Double> weights = rules.isEmpty() ? Map.of() : Objects.requireNonNull(history).masks
					.computeIfAbsent(frame.snapshot().instanceId(), _ -> new LcBoneMask.Playback())
					.sample(frame.snapshot().playbackRevision(), rules, geoState, renderTick);
			layers.add(new LcPlayerPoseFrame.Layer(frame, pose, policy, Map.copyOf(channels), weights));
		}

		var external = new LinkedHashMap<Identifier, LcSkeletalPose>();
		for (var entry : LcPlayerPoseSources.sources().entrySet()) {
			boolean requested = layers.stream().anyMatch(layer -> layer.policy().sources().containsKey(entry.getKey()));
			if (requested) {
				external.put(entry.getKey(), entry.getValue().sample(player, state, partialTick));
			}
		}

		geoState.addGeckolibData(POSE_FRAME, new LcPlayerPoseFrame(player.getUUID(), renderTick, layers, external));
	}

	private static Set<Channel> unionChannels(Set<Channel> first, Set<Channel> second) {
		var channels = EnumSet.noneOf(Channel.class);
		channels.addAll(first);
		channels.addAll(second);
		return Set.copyOf(channels);
	}

	public static @Nullable LcPlayerPoseFrame frame(AvatarRenderState state) {
		return (Object) state instanceof GeoRenderState geoState ? geoState.getGeckolibData(POSE_FRAME) : null;
	}

	public static @Nullable ModelHistory modelHistory(LcPlayerPoseFrame frame, PlayerModel model) {
		if (!frame.active()) {
			var history = HISTORIES.get(frame.playerId());
			return history == null ? null : history.models.get(model);
		}
		return HISTORIES.computeIfAbsent(frame.playerId(), _ -> new History()).models
				.computeIfAbsent(model, _ -> new ModelHistory());
	}

	public static void discardPlayback(LcAnimationSnapshot snapshot) {
		var level = Minecraft.getInstance().level;
		var policy = snapshot.playerPolicy();
		if (policy == null || level == null || !(level.getEntity(snapshot.ownerEntityId()) instanceof Player player)) {
			return;
		}
		var history = HISTORIES.get(player.getUUID());
		if (history != null) {
			for (var model : history.models.values()) {
				model.mixer.discard(policy.layer(), snapshot.instanceId());
				model.playbacks.remove(snapshot.instanceId());
			}
		}
	}

	public static void releaseModel(LcPlayerPoseFrame frame, PlayerModel model) {
		var history = HISTORIES.get(frame.playerId());
		if (history == null) {
			return;
		}
		history.models.remove(model);
		if (history.models.isEmpty() && history.masks.isEmpty()) {
			HISTORIES.remove(frame.playerId());
		}
	}

	public static void tick() {
		refreshResources();
		var level = Minecraft.getInstance().level;
		if (level == null) {
			clear();
			return;
		}

		HISTORIES.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
	}

	private static void refreshResources() {
		var models = GeckoLibResources.getBakedModels();
		var animations = GeckoLibResources.getBakedAnimations();
		if (modelGeneration == models && animationGeneration == animations) {
			return;
		}

		modelGeneration = models;
		animationGeneration = animations;
		HISTORIES.clear();
		LcPlayerAnimationSampler.clear();
	}

	public static void clear() {
		HISTORIES.clear();
		LcPlayerAnimationSampler.clear();
	}

	private static class History {
		private final Map<UUID, LcBoneMask.Playback> masks = new HashMap<>();
		private final Map<PlayerModel, ModelHistory> models = new IdentityHashMap<>();
	}

	/// 每个实际模型独立保存姿态；盔甲模型不复用主玩家模型的枢轴或可变字段。
	public static class ModelHistory {
		private final Map<HumanoidArm, LcHeldItemTrack> heldItems = new EnumMap<>(HumanoidArm.class);
		public final LcPlayerAnimationMixer mixer = new LcPlayerAnimationMixer();
		public final Map<UUID, MappedPlayback> playbacks = new HashMap<>();
		public @Nullable LcPlayerModelPose displayed;
		public @Nullable LcPlayerPoseFrame frame;

		protected Set<String> changedItemBones(AvatarRenderState state) {
			var changed = new HashSet<String>();
			for (var arm : HumanoidArm.values()) {
				var stack = arm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
				var previous = heldItems.get(arm);
				var current = !stack.isEmpty() && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon ? LcHeldItemTrack.capture(arm, stack) : null;
				if (Objects.equals(previous, current)) {
					continue;
				}

				if (previous != null) {
					changed.add(LcPlayerItemTransform.bone(arm));
					heldItems.remove(arm);
				}
				if (current != null) {
					heldItems.put(arm, current);
				}
			}
			return changed;
		}
	}

	public record MappedPlayback(long revision, boolean stopped, LcPlayerModelPose mapped) {
	}
}
