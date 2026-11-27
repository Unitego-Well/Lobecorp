package org.unitego.lobecorp.client.animation;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.base.BoneSnapshots;
import org.unitego.lobecorp.animation.LcBoneMask;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime;
import org.unitego.lobecorp.animation.pose.ILcAnimationQueries;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.runtime.LcAnimationClock;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.config.client.VisualQualityConfig;
import org.unitego.lobecorp.network.tc.animation.LcAnimationStatePayload;
import org.unitego.lobecorp.network.ts.animation.LcAnimationContentRequestPayload;
import org.unitego.lobecorp.registry.animation.TheQueenOfHatredAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil.Event;
import org.unitego.lobecorp.util.animation.LcVisualQualityUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredBeamAnimation;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredBeamAnimation.Phase;

import java.util.*;
import java.util.function.Predicate;

/// 客户端安装权威结果并进行视觉插值，不执行服务端行为或历史时间线回调。
public class LcClientAnimations {
	private static final double SPEED_CORRECTION_TICKS = 8;
	private static final Map<UUID, Frame> FRAMES = new LinkedHashMap<>();
	private static final int CONTENT_RETRY_INTERVAL = 60;
	private static final Map<UUID, ResourceWait> PENDING = new LinkedHashMap<>();
	private static final Map<UUID, LcAnimationStatePayload> STATES = new HashMap<>();
	private static final Map<UUID, Long> RECEIVED_TICKS = new HashMap<>();
	private static long nextContentRetry;

	public static void retryPendingContent() {
		var connection = Minecraft.getInstance().getConnection();
		long now = gameTime();
		PENDING.keySet().removeIf(id -> {
			var state = STATES.get(id);
			if (state == null) {
				return true;
			}
			var policy = state.playerPolicy();
			long serverNow = state.serverTick() + Math.max(0, now - RECEIVED_TICKS.getOrDefault(id, now));
			if (state.stopped() && (policy == null || !state.termination().allowsFade()
					|| serverNow >= state.stoppedTick() + policy.transitions().fadeOutTicks())) {
				STATES.remove(id);
				RECEIVED_TICKS.remove(id);
				return true;
			}
			return false;
		});
		if (PENDING.isEmpty() || connection == null || now < nextContentRetry) {
			return;
		}
		nextContentRetry = now + CONTENT_RETRY_INTERVAL;
		var id = PENDING.entrySet().stream().filter(entry -> entry.getValue() == ResourceWait.CONTENT)
				.map(Map.Entry::getKey).findFirst().orElse(null);
		if (id == null) {
			return;
		}
		PENDING.remove(id);
		PENDING.put(id, ResourceWait.CONTENT);
		var state = Objects.requireNonNull(STATES.get(id));
		var version = state.contentVersion();
		if (LcClientAnimationContents.get(version) != null) {
			contentReady(version);
			return;
		}
		if (connection.getConnection().isMemoryConnection()) {
			return;
		}

		if (LcClientAnimationContents.shouldRetry(version)) {
			ClientPacketDistributor.sendToServer(new LcAnimationContentRequestPayload(id));
		}
	}

	public static void accept(LcAnimationStatePayload payload) {
		var previous = STATES.get(payload.instanceId());
		if (!payload.full()) {
			if (previous == null) {
				return;
			}
			payload = payload.merge(previous);
		}
		if (payload.stopped() && !payload.termination().allowsFade()) {
			remove(payload.instanceId());
			return;
		}

		STATES.put(payload.instanceId(), payload);
		RECEIVED_TICKS.put(payload.instanceId(), gameTime());
		if (PENDING.get(payload.instanceId()) == ResourceWait.CLIP && previous != null
				&& previous.contentVersion().equals(payload.contentVersion()) && previous.animationName().equals(payload.animationName())) {
			return;
		}
		install(payload);
	}

	private static void install(LcAnimationStatePayload payload) {
		var content = LcClientAnimationContents.get(payload.contentVersion());
		if (content == null || !LcClientAnimationResources.hasPreparedClip(content, payload.animationName())) {
			var removed = FRAMES.remove(payload.instanceId());
			if (removed != null && removed.current.playerPolicy() != null) {
				LcPlayerAnimationRuntime.discardPlayback(removed.current);
			}
			PENDING.put(payload.instanceId(), content == null ? ResourceWait.CONTENT : ResourceWait.CLIP);
			return;
		}

		PENDING.remove(payload.instanceId());
		long now = gameTime();
		long elapsed = Math.max(0, now - RECEIVED_TICKS.getOrDefault(payload.instanceId(), now));
		accept(payload.snapshot(content, payload.serverTick() + elapsed));
	}

	public static void accept(LcAnimationSnapshot snapshot) {
		if (snapshot.stopped() && !snapshot.termination().allowsFade()) {
			if (FRAMES.containsKey(snapshot.instanceId()) || STATES.containsKey(snapshot.instanceId())) {
				LcAnimationDebugUtil.state(Event.CLIENT_STATE, snapshot);
			}

			remove(snapshot.instanceId());
			return;
		}

		FRAMES.compute(snapshot.instanceId(), (_, previous) -> {
			if (previous != null && (!previous.current.content().version().equals(snapshot.content().version())
					|| !previous.current.animationName().equals(snapshot.animationName())
					|| !previous.current.definitionId().equals(snapshot.definitionId())
					|| previous.current.ownerEntityId() != snapshot.ownerEntityId())) {
				previous = null;
			}

			if (previous == null || previous.current.playbackRevision() != snapshot.playbackRevision()
					|| previous.current.stopped() != snapshot.stopped()) {
				LcAnimationDebugUtil.state(Event.CLIENT_STATE, snapshot);
			}

			long now = gameTime();
			boolean resetClock = previous == null || previous.current.playbackRevision() != snapshot.playbackRevision()
					|| previous.current.paused() != snapshot.paused()
					|| previous.current.stopped() != snapshot.stopped();
			boolean changedSpeed = previous != null && Double.compare(previous.current.speed(), snapshot.speed()) != 0;
			boolean reanchor = resetClock || changedSpeed;
			double anchor = resetClock ? snapshot.timeSeconds()
					: changedSpeed ? playbackTime(previous, 0) : previous.clockSeconds;
			double correction = resetClock ? 0 : changedSpeed
					? snapshot.timeSeconds() - anchor : previous.clockCorrection;
			return new Frame(previous == null ? snapshot : previous.current, snapshot, now,
					anchor, reanchor ? now : previous.clockTick, correction,
					previous == null ? snapshot.parameters().getOrDefault("q.life_time", 0.0)
							* LcAnimationInstance.TICKS_PER_SECOND - now : previous.ageOffset,
					previous == null ? TheQueenOfHatredAnimationDefinitions.isBeam(snapshot.definitionId())
							? new CodePoseCache() : null : previous.codePose,
					previous == null ? new LcBoneMask.Playback() : previous.mask);
		});
	}

	public static void contentReady(String version) {
		for (var id : List.copyOf(PENDING.keySet())) {
			var payload = STATES.get(id);
			if (PENDING.get(id) == ResourceWait.CONTENT && payload != null && payload.contentVersion().equals(version)) {
				install(payload);
			}
		}
	}

	public static void resourcesReloaded() {
		for (var payload : List.copyOf(STATES.values())) {
			var id = payload.instanceId();
			if (PENDING.get(id) == ResourceWait.CONTENT) {
				continue;
			}
			var content = LcClientAnimationContents.get(payload.contentVersion());
			if (PENDING.get(id) == ResourceWait.CLIP || content == null
					|| !LcClientAnimationResources.hasPreparedClip(content, payload.animationName())) {
				install(payload);
			}
		}
	}

	public static @Nullable LcAnimationSnapshot snapshot(UUID id) {
		var frame = FRAMES.get(id);
		return frame == null ? null : frame.current;
	}

	public static List<LcAnimationSnapshot> snapshots() {
		pruneExpired();
		return FRAMES.values().stream().map(frame -> frame.current).filter(snapshot -> !snapshot.stopped()).toList();
	}

	public static @Nullable LcAnimationSnapshot snapshotForEntity(int entityId, Predicate<LcAnimationSnapshot> filter) {
		for (var frame : FRAMES.values()) {
			if (frame.current.ownerEntityId() == entityId && !frame.current.stopped() && filter.test(frame.current)) {
				return frame.current;
			}
		}
		return null;
	}

	/// 用服务器时钟定位动画采样；已展示的层由模型历史驱动过渡，迟到的退场保留剩余进度。
	public static List<PlayerFrame> playerFrames(int entityId, float partialTick) {
		pruneExpired();
		List<PlayerFrame> result = new ArrayList<>();
		for (var frame : FRAMES.values()) {
			var snapshot = frame.current;
			var policy = snapshot.playerPolicy();
			if (snapshot.ownerEntityId() != entityId || policy == null) {
				continue;
			}

			double time = snapshot.timeSeconds();
			if (!snapshot.paused() && !snapshot.stopped()) {
				time = playbackTime(frame, partialTick);
			} else if (snapshot.stopped() && snapshot.visualRetirement() && !snapshot.paused()) {
				time += Math.max(0, renderServerTick(frame, partialTick) - snapshot.stoppedTick())
						* snapshot.speed() / LcAnimationInstance.TICKS_PER_SECOND;
			}

			double fadeIn = fadeInProgress(frame, partialTick, policy);
			double fadeOut = fadeOutProgress(frame, partialTick, policy);
			result.add(new PlayerFrame(snapshot.withPoseOverrides(poseOverrides(frame, partialTick)), time, fadeIn, fadeOut));
		}

		return List.copyOf(result);
	}

	private static double fadeInProgress(Frame frame, float partialTick, LcPlayerAnimationPolicy policy) {
		double now = renderServerTick(frame, partialTick);
		int fadeIn = policy.transitions().fadeInTicks();
		double entryTime = frame.current.visualRetirement()
				? Math.min(now, frame.current.visualRetirementTick())
				: frame.current.stopped() ? Math.min(now, frame.current.stoppedTick()) : now;
		return fadeIn <= 0 ? 1 : Math.clamp((entryTime - frame.current.startedTick()) / fadeIn, 0, 1);
	}

	private static double fadeOutProgress(Frame frame, float partialTick, LcPlayerAnimationPolicy policy) {
		if (!frame.current.stopped()) {
			return 0;
		}

		int fadeOut = policy.transitions().fadeOutTicks();
		return fadeOut <= 0 ? 1 : Math.clamp((renderServerTick(frame, partialTick) - frame.current.stoppedTick()) / fadeOut, 0, 1);
	}

	private static double renderServerTick(Frame frame, float partialTick) {
		return frame.current.serverTick() + Math.max(0, gameTime() - frame.receivedTick + partialTick);
	}

	/// 使用既有收包时钟外推显示阶段，不依赖动作片段是否已到末帧。
	public static double renderServerTick(UUID id, float partialTick) {
		var frame = FRAMES.get(id);
		return frame == null ? 0 : renderServerTick(frame, partialTick);
	}

	private static double playbackTime(Frame frame, float partialTick) {
		if (frame.current.paused() || frame.current.stopped()) {
			return frame.current.timeSeconds();
		}

		double renderTick = gameTime() + (double) partialTick;
		double speed = frame.current.speed();
		double time = LcAnimationClock.sampleTime(frame.clockSeconds, frame.clockTick, renderTick, speed, false);
		if (speed <= 0) {
			return time;
		}

		double duration = Math.max(SPEED_CORRECTION_TICKS,
				Math.abs(frame.clockCorrection) * LcAnimationInstance.TICKS_PER_SECOND / speed);
		double progress = Math.clamp((renderTick - frame.clockTick) / duration, 0, 1);
		return Math.max(0, time + frame.clockCorrection * progress);
	}

	public static double animationTime(UUID id, float partialTick) {
		var frame = FRAMES.get(id);
		return frame == null ? 0 : playbackTime(frame, partialTick);
	}

	private static void pruneExpired() {
		FRAMES.values().removeIf(frame -> {
			boolean expired = frame.current.stopped()
					&& (frame.current.playerPolicy() == null || !frame.current.termination().allowsFade()
					|| renderServerTick(frame, 0) >= frame.current.stoppedTick()
					+ frame.current.playerPolicy().transitions().fadeOutTicks());
			if (expired) {
				LcAnimationDebugUtil.state(Event.CLIENT_EXPIRED, frame.current);
			}

			return expired;
		});
	}

	public static @Nullable LcSkeletalPose entityPose(int entityId) {
		return visualPoseForEntity(entityId, 1);
	}

	/// 只查询策略资格，不采样骨骼；已停止但仍淡出的玩家帧继续参与判断。
	public static boolean hasPlayerAnimation(int entityId, boolean requireFirstPersonArms) {
		pruneExpired();
		for (var frame : FRAMES.values()) {
			var snapshot = frame.current;
			var policy = snapshot.playerPolicy();
			if (snapshot.ownerEntityId() == entityId && policy != null
					&& (!requireFirstPersonArms || policy.firstPersonArms() && policy.weight() > 0)) {
				return true;
			}
		}
		return false;
	}

	public static boolean hasEntityAnimation(int entityId) {
		return FRAMES.values().stream().anyMatch(frame -> frame.current.ownerEntityId() == entityId);
	}

	public static boolean hasEntityAnimation(int entityId, Predicate<LcAnimationSnapshot> predicate) {
		for (var frame : FRAMES.values()) {
			if (frame.current.ownerEntityId() == entityId && predicate.test(frame.current)) {
				return true;
			}
		}

		return false;
	}

	/// 女皇代码动作与仍在推进的基础控制器混合；过渡时钟不依赖网络包间隔或已保持的片段时间。
	public static double beamPoseWeight(int entityId, float partialTick) {
		for (var frame : FRAMES.values()) {
			var snapshot = frame.current;
			if (snapshot.ownerEntityId() == entityId && frame.codePose != null) {
				return beamPoseWeight(frame, partialTick);
			}
		}
		return 1;
	}

	private static double beamPoseWeight(Frame frame, float partialTick) {
		var snapshot = frame.current;
		var values = snapshot.parameters();
		var phase = values.getOrDefault(TheQueenOfHatredBeamAnimation.PHASE, 0.0).intValue();
		if (phase == Phase.OUTPUT.ordinal()) {
			return 1;
		}

		double tick = snapshot.paused() ? snapshot.serverTick() : renderServerTick(frame, partialTick);
		var fps = codeSampleFps(frame);
		if (fps > 0) {
			tick = Math.floor(tick * fps / LcAnimationInstance.TICKS_PER_SECOND) * LcAnimationInstance.TICKS_PER_SECOND / fps;
		}
		var elapsed = Math.max(0, tick - values.getOrDefault(TheQueenOfHatredBeamAnimation.PHASE_STARTED_TICK, tick));
		var ticks = values.getOrDefault(phase == Phase.RECOVERY.ordinal()
				? TheQueenOfHatredBeamAnimation.RECOVERY_TICKS : TheQueenOfHatredBeamAnimation.WINDUP_TICKS, 0.0);
		var progress = ticks <= 0 ? 1 : Math.clamp(elapsed / ticks, 0, 1);
		var eased = progress * progress * (3 - 2 * progress);
		return phase == Phase.RECOVERY.ordinal() ? 1 - eased : eased;
	}

	public static @Nullable LcSkeletalPose visualPoseForEntity(int entityId, float partialTick) {
		LcSkeletalPose result = null;
		for (var entry : FRAMES.entrySet()) {
			if (entry.getValue().current.ownerEntityId() != entityId) {
				continue;
			}

			var pose = visualPose(entry.getKey(), partialTick);
			if (pose != null) {
				result = result == null ? pose : result.overlay(pose);
			}
		}

		return result;
	}

	public static boolean applyEntityLayers(int entityId, float partialTick, RenderPassInfo<?> pass, BoneSnapshots snapshots) {
		boolean applied = false;
		for (var entry : FRAMES.entrySet()) {
			var frame = entry.getValue();
			var current = frame.current;
			if (current.ownerEntityId() != entityId) {
				continue;
			}
			var pose = visualPose(entry.getKey(), partialTick);
			if (pose == null) {
				continue;
			}
			var rules = LcAnimationDefinitions.find(current.definitionId()).map(definition -> definition.boneMasks()).orElse(List.of());
			var state = pass.renderState();
			Map<String, Double> weights = rules.isEmpty() ? Map.of() : frame.mask.sample(current.playbackRevision(), rules, state, state.getAnimatableAge());
			float weight = frame.codePose != null ? (float) beamPoseWeight(frame, partialTick) : 1;
			LcAnimationBoneAdapter.apply(pose, snapshots, weight, weights);
			applied = true;
		}
		return applied;
	}

	public static @Nullable LcSkeletalPose visualPose(UUID id, float partialTick) {
		var frame = FRAMES.get(id);
		if (frame == null) {
			return null;
		}

		var fps = codeSampleFps(frame);
		var cache = frame.codePose;
		double tick = gameTime() + (double) partialTick;
		long bucket = fps > 0 ? (long) Math.floor(tick * fps / LcAnimationInstance.TICKS_PER_SECOND) : 0;
		var generation = GeckoLibResources.getBakedModels();
		var phase = frame.current.parameters().getOrDefault(TheQueenOfHatredBeamAnimation.PHASE, 0.0);
		if (fps > 0 && cache != null && cache.pose != null && cache.fps == fps && cache.bucket == bucket
				&& cache.revision == frame.current.playbackRevision() && Double.compare(cache.phase, phase) == 0
				&& cache.generation == generation) {
			return cache.pose;
		}
		var pose = sampleVisualPose(frame, partialTick);
		if (cache != null) {
			cache.pose = fps > 0 ? pose : null;
			cache.fps = fps;
			cache.bucket = bucket;
			cache.revision = frame.current.playbackRevision();
			cache.phase = phase;
			cache.generation = generation;
		}
		return pose;
	}

	/// 只为已替代 action 控制器的本模组女皇代码动作沿用其距离设置与豁免。
	private static int codeSampleFps(Frame frame) {
		var cache = frame.codePose;
		var level = Minecraft.getInstance().level;
		if (cache == null || level == null || !VisualQualityConfig.ANIMATIONS.get()
				|| !(level.getEntity(frame.current.ownerEntityId()) instanceof TheQueenOfHatred queen)) {
			return 0;
		}
		var id = BuiltInRegistries.ENTITY_TYPE.getKey(queen.getType());
		var excluded = VisualQualityConfig.ANIMATION_EXEMPT.get();
		if (!id.getNamespace().equals(Lobecorp.NAMESPACE) || !excluded.isEmpty() && excluded.contains(id.toString())
				|| VisualQualityConfig.CONTROLLER_EXEMPT.get().contains("action")) {
			cache.band = 0;
			return 0;
		}
		var distance = Minecraft.getInstance().gameRenderer.getMainCamera().position().distanceTo(queen.position());
		cache.band = LcVisualQualityUtil.band(distance, cache.band, VisualQualityConfig.ANIMATION_NEAR.get(),
				VisualQualityConfig.ANIMATION_FAR.get(), VisualQualityConfig.HYSTERESIS.get());
		return cache.band == 0 ? 0 : cache.band == 1 ? VisualQualityConfig.MEDIUM_FPS.get() : VisualQualityConfig.FAR_FPS.get();
	}

	private static LcSkeletalPose sampleVisualPose(Frame frame, float partialTick) {
		boolean revised = frame.previous.playbackRevision() != frame.current.playbackRevision();
		var weight = revised ? 1 : weight(frame, partialTick);
		var clip = LcGeckoResources.visualClip(frame.current.content(), frame.current.animationName());
		if (clip == null) {
			clip = LcGeckoResources.contentClip(frame.current.content(), frame.current.animationName());
		}
		if (clip == null) {
			return LcSkeletalPose.empty();
		}

		var time = frame.current.paused() || frame.current.stopped()
				? frame.current.timeSeconds() : playbackTime(frame, partialTick);
		var duration = clip.durationSeconds();
		var sampleTime = duration <= 0 ? 0 : clip.looping()
				? time - Math.floor(time / duration) * duration : Math.clamp(time, 0, duration);
		var queries = new VisualQueries(frame.current.parameters());
		if (!revised) {
			queries.interpolate(frame.previous.parameters(), frame.current.parameters(), weight,
					name -> name.contains(".ik_target_") || name.endsWith(".ik"));
		}
		queries.useVisualTime(sampleTime, (frame.ageOffset + gameTime() + partialTick) / LcAnimationInstance.TICKS_PER_SECOND,
				frame.current.paused() || frame.current.stopped() ? 0 : frame.current.speed() / LcAnimationInstance.TICKS_PER_SECOND);
		var pose = clip.sample(sampleTime, queries);
		if (frame.codePose != null) {
			var previousPitch = frame.previous.parameters().getOrDefault("q.head_x_rotation", 0.0);
			var currentPitch = frame.current.parameters().getOrDefault("q.head_x_rotation", previousPitch);
			var pitch = (float) (previousPitch + (currentPitch - previousPitch) * weight);
			queries.variables.put(TheQueenOfHatredAnimationDefinitions.AIM_PITCH, (double) pitch);
		}
		var basePose = pose;
		var playbackTime = time;
		var content = frame.current.content();
		pose = LcAnimationDefinitions.find(frame.current.definitionId())
				.map(definition -> definition.samplePose(queries, basePose, playbackTime, frame.current.parameters(), name -> {
					var visual = LcGeckoResources.visualClip(content, name);
					return visual == null ? LcGeckoResources.contentClip(content, name) : visual;
				})).orElse(basePose);
		return removeRootChannels(pose.overlay(poseOverrides(frame, partialTick)), frame.current);
	}

	private static LcSkeletalPose poseOverrides(Frame frame, float partialTick) {
		var snapshot = frame.current;
		return snapshot.stopped() || frame.previous.playbackRevision() != snapshot.playbackRevision()
				? snapshot.poseOverrides() : snapshot.poseOverrides().interpolateFrom(frame.previous.poseOverrides(), weight(frame, partialTick));
	}

	public static @Nullable LcTransform worldTransform(UUID id, float partialTick) {
		var frame = FRAMES.get(id);
		if (frame == null) {
			return null;
		}

		return frame.previous.playbackRevision() != frame.current.playbackRevision() ? frame.current.worldTransform()
				: frame.previous.worldTransform().interpolate(frame.current.worldTransform(), weight(frame, partialTick));
	}

	private static LcSkeletalPose removeRootChannels(LcSkeletalPose pose, LcAnimationSnapshot snapshot) {
		if (snapshot.rootBone() == null) {
			return pose;
		}

		var root = pose.get(snapshot.rootBone());
		var position = root.position();
		var axes = snapshot.rootAxes();
		var stripped = new Vec3(axes.contains(LcRootMotion.Axis.X) ? 0 : position.x,
				axes.contains(LcRootMotion.Axis.Y) ? 0 : position.y, axes.contains(LcRootMotion.Axis.Z) ? 0 : position.z);
		var angles = pose.rotationAngles(snapshot.rootBone());
		return pose.withBone(snapshot.rootBone(), new LcTransform(stripped, root.rotation(), root.scale()))
				.withEulerRotation(snapshot.rootBone(), angles);
	}

	private static double weight(Frame frame, float partialTick) {
		return Math.clamp(gameTime() - frame.receivedTick + partialTick, 0, 1);
	}

	private static long gameTime() {
		var level = Minecraft.getInstance().level;
		return level == null ? 0 : level.getGameTime();
	}

	public static void remove(UUID id) {
		var frame = FRAMES.remove(id);
		if (frame != null && frame.current.playerPolicy() != null) {
			LcPlayerAnimationRuntime.discardPlayback(frame.current);
		}
		PENDING.remove(id);
		STATES.remove(id);
		RECEIVED_TICKS.remove(id);
	}

	public static void remove(UUID id, LcAnimationTermination reason) {
		var state = STATES.remove(id);
		if (reason.allowsFade() && state != null && state.stopped() && PENDING.containsKey(id)) {
			STATES.put(id, state);
			return;
		}
		boolean removed = PENDING.remove(id) != null;
		RECEIVED_TICKS.remove(id);
		var frame = FRAMES.get(id);
		if (!reason.allowsFade() || frame == null || !frame.current.stopped()) {
			FRAMES.remove(id);
			removed |= frame != null;
			if (!reason.allowsFade() && frame != null && frame.current.playerPolicy() != null) {
				LcPlayerAnimationRuntime.discardPlayback(frame.current);
			}
		}

		if (removed) {
			LcAnimationDebugUtil.removed(id, reason);
		}

		pruneExpired();
	}

	public static void clearWorld() {
		LcAnimationDebugUtil.clearWorld(FRAMES.size(), PENDING.size());
		FRAMES.clear();
		PENDING.clear();
		STATES.clear();
		RECEIVED_TICKS.clear();
		nextContentRetry = 0;
		LcAnimationDisplays.clear();
	}

	public static void clear() {
		clearWorld();
		LcClientAnimationContents.clear();
		LcClientAnimationResources.clearConnectionContent();
	}

	public record PlayerFrame(LcAnimationSnapshot snapshot, double timeSeconds, double fadeInProgress, double fadeOutProgress) {
	}

	private enum ResourceWait { CONTENT, CLIP }

	private static class CodePoseCache {
		private @Nullable LcSkeletalPose pose;
		private @Nullable Object generation;
		private long bucket, revision;
		private int band, fps;
		private double phase;
	}

	private record Frame(LcAnimationSnapshot previous, LcAnimationSnapshot current, long receivedTick,
	                     double clockSeconds, long clockTick, double clockCorrection,
	                     double ageOffset, @Nullable CodePoseCache codePose, LcBoneMask.Playback mask) {
	}

	/// 每次视觉采样从权威参数副本开始，变量赋值不随帧率或附着数量累积。
	private static class VisualQueries implements ILcAnimationQueries {
		private final Map<String, Double> variables = new HashMap<>();

		private VisualQueries(Map<String, Double> parameters) {
			parameters.forEach((name, value) -> variables.put(normalize(name), value));
		}

		private static String normalize(String name) {
			return name.replace("query.", "q.").replace("variable.", "v.").replace("temp.", "t.");
		}

		private void useVisualTime(double time, double age, double delta) {
			variables.put("q.anim_time", time);
			variables.put("q.life_time", age);
			variables.put("q.delta_time", delta);
		}

		private void interpolate(Map<String, Double> previous, Map<String, Double> current, double weight,
		                         Predicate<String> filter) {
			for (var entry : current.entrySet()) {
				if (!filter.test(entry.getKey())) {
					continue;
				}

				var before = previous.get(entry.getKey());
				if (before == null) {
					continue;
				}

				variables.put(normalize(entry.getKey()),
						before + (entry.getValue() - before) * weight);
			}
		}

		@Override
		public double get(String name) {
			var key = normalize(name);
			var value = variables.get(key);
			if (value != null) {
				return value;
			}

			if (key.startsWith("v.") || key.startsWith("t.")) {
				return variables.getOrDefault(key.substring(2), 0.0);
			}

			return 0;
		}

		@Override
		public void set(String name, double value) {
			var key = normalize(name);
			if (!key.startsWith("v.") && !key.startsWith("t.")) {
				return;
			}

			variables.put(key, value);
		}
	}
}
