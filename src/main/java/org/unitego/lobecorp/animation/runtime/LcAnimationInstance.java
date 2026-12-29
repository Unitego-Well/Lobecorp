package org.unitego.lobecorp.animation.runtime;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.definition.ILcAnimationBehavior;
import org.unitego.lobecorp.animation.definition.LcAnimationBehaviorKey;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.lobecorp.attachment.*;
import org.unitego.lobecorp.attachment.adapter.EntityAnimationTarget;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil.Event;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 一次服务端权威播放；固定资源版本，运行期参数与显式内容修改仍可改变本实例。
public class LcAnimationInstance {
	/// Minecraft 逻辑时钟的每秒刻数，资源时间使用秒。
	public static final double TICKS_PER_SECOND = 20;
	private static final String DIFFERENT_LEVEL = "Animation attachment must belong to the same level";
	private static final String ROOT_REQUIRED = "Root motion mapping requires a top-level skeleton bone";

	private final UUID id = UUID.randomUUID();
	private final ServerLevel level;
	@Nullable
	private final Entity sourceEntity;
	private final ILcTransformTarget ownerTarget;
	private final Identifier definitionId;
	private final LcAnimationDefinition definition;
	private final List<ILcAnimationBehavior> behaviors;
	private final Map<String, Double> parameters = new LinkedHashMap<>();
	private final List<LcAttachmentBinding> attachments = new ArrayList<>();
	private LcAnimationContent content;
	private LcSkeleton skeleton;
	private LcAnimationClip clip;
	private LcSkeletalPose rawPose;
	private LcSkeletalPose pose = LcSkeletalPose.empty();
	private LcSkeletalPose poseOverrides;
	@Nullable
	private LcPlayerAnimationPolicy playerPolicy;
	private long startedTick;
	private long stoppedTick = -1;
	private long visualRetirementTick = -1;
	private long playbackRevision;
	private LcAnimationTermination termination = LcAnimationTermination.NONE;
	private double timeSeconds;
	private double speed = 1;
	private boolean paused;
	private long freezeUntilTick;
	private boolean stopped;
	private boolean visualRetirement;
	private Set<LcHeldItemTrack> itemTracks = Set.of();
	private boolean finishPending;
	private boolean automaticStop = true;
	private boolean stopAfterFirstPass;
	private int startedBehaviorCount;
	private long lastTick = Long.MIN_VALUE;
	private long timelineRevision;
	private double lastDeltaSeconds;

	public LcAnimationInstance(ServerLevel level, @Nullable Entity sourceEntity, ILcTransformTarget ownerTarget,
	                           Identifier definitionId, LcAnimationDefinition definition, LcAnimationContent source) {
		if (ownerTarget.level() != level || sourceEntity != null && sourceEntity.level() != level) {
			throw new IllegalArgumentException(DIFFERENT_LEVEL);
		}

		this.level = level;
		this.sourceEntity = sourceEntity;
		this.ownerTarget = ownerTarget;
		this.definitionId = definitionId;
		this.definition = definition;
		this.playerPolicy = definition.playerPolicy();
		this.startedTick = level.getGameTime();
		installContent(LcGeckoResources.serverDerived(definitionId, definition, source));
		this.behaviors = definition.createBehaviors();
		var sampled = sampleResult(0, 0, parameters);
		rawPose = sampled.pose();
		poseOverrides = consumeOverrideRootChannels(sampled.overrides());
		pose = consumeRootChannels(rawPose);
	}

	/// Java 修饰器只在服务端执行；声明骨骼同步最终绝对全部通道，不按数值变化猜测所有权。
	private static LcSkeletalPose absoluteOverrides(Set<String> names, LcSkeletalPose modified) {
		Map<String, LcTransform> bones = new LinkedHashMap<>();
		Map<String, Vec3> rotations = new LinkedHashMap<>();

		for (var name : names) {
			bones.put(name, modified.get(name));
			var angles = modified.eulerRotations().get(name);
			if (angles != null) {
				rotations.put(name, angles);
			}
		}

		return new LcSkeletalPose(bones, rotations);
	}

	private static Vec3 selectAxes(Vec3 value, Set<LcRootMotion.Axis> axes) {
		return new Vec3(axes.contains(LcRootMotion.Axis.X) ? value.x : 0,
				axes.contains(LcRootMotion.Axis.Y) ? value.y : 0,
				axes.contains(LcRootMotion.Axis.Z) ? value.z : 0);
	}

	private static boolean sameActivePolicy(@Nullable LcPlayerAnimationPolicy previous,
	                                        @Nullable LcPlayerAnimationPolicy next) {
		if (previous == null || next == null) {
			return previous == next;
		}

		var before = previous.transitions();
		var after = next.transitions();
		return previous.sources().equals(next.sources())
				&& previous.bones().equals(next.bones())
				&& previous.channels().equals(next.channels())
				&& Double.compare(previous.weight(), next.weight()) == 0
				&& previous.priority() == next.priority()
				&& previous.layer().equals(next.layer())
				&& previous.firstPersonArms() == next.firstPersonArms()
				&& before.fadeInTicks() == after.fadeInTicks()
				&& before.fadeInTransitionMode() == after.fadeInTransitionMode()
				&& before.fadeInRotationTransitionMode() == after.fadeInRotationTransitionMode()
				&& before.animationTransitionMode() == after.animationTransitionMode()
				&& before.rotationTransitionMode() == after.rotationTransitionMode()
				&& before.blendType() == after.blendType();
	}

	public UUID id() {
		return id;
	}

	public ServerLevel level() {
		return level;
	}

	@Nullable
	public Entity sourceEntity() {
		return sourceEntity;
	}

	public ILcTransformTarget ownerTarget() {
		return ownerTarget;
	}

	public LcAnimationDefinition definition() {
		return definition;
	}

	public <T extends ILcAnimationBehavior> T behavior(LcAnimationBehaviorKey<T> key) {
		return key.type().cast(behaviors.get(definition.behaviorIndex(key)));
	}

	/// 显式跳转或内容替换的版本，用于丢弃外部连续检测历史。
	public long timelineRevision() {
		return timelineRevision;
	}

	public long loopCycle() {
		return clip.looping() && clip.durationSeconds() > 0 ? (long) Math.floor(timeSeconds / clip.durationSeconds()) : 0;
	}

	public double timeSeconds() {
		return timeSeconds;
	}

	public boolean completedFirstPass() {
		return timeSeconds >= clip.durationSeconds();
	}

	public LcSkeletalPose pose() {
		return pose;
	}

	public boolean isStopped() {
		return stopped || visualRetirement;
	}

	public boolean isFullyStopped() {
		return stopped;
	}

	public void setItemTracks(Set<LcHeldItemTrack> tracks) {
		if (!isStopped()) {
			itemTracks = Set.copyOf(tracks);
		}
	}

	public LcAnimationTermination termination() {
		return termination;
	}

	public @Nullable LcPlayerAnimationPolicy playerPolicy() {
		return playerPolicy;
	}

	/// 现有 at/onTick 回调可切换本次视觉策略，资源时间与实际行为不因此重启。
	public void setPlayerPolicy(@Nullable LcPlayerAnimationPolicy policy) {
		if (stopped) {
			return;
		}

		if (!Objects.equals(playerPolicy, policy)) {
			boolean activeChanged = !sameActivePolicy(playerPolicy, policy);
			playerPolicy = policy;
			if (activeChanged) {
				markVisualRevision();
			}
			logDebug(Event.SERVER_POLICY);
		}
	}

	/// 参数变化重建当前位置的采样基线，不把轨迹幅度的变化补成瞬移。
	public void setParameter(String name, double value) {
		if (stopped || name == null || !Double.isFinite(value)) {
			return;
		}

		String parameter = name.replace("variable.", "v.").replace("temp.", "t.");

		if (parameter.startsWith("q.") || parameter.startsWith("query.")) {
			return;
		}

		if (!parameter.startsWith("v.") && !parameter.startsWith("t.")) {
			parameter = "v." + parameter;
		}

		var previousParameters = new LinkedHashMap<>(parameters);
		parameters.put(parameter, value);

		try {
			rebasePose();
		} catch (RuntimeException | Error exception) {
			parameters.clear();
			parameters.putAll(previousParameters);
			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Failed to update animation parameter; previous value retained: {}", name, exception);
		}
	}

	public void removeParameter(String name) {
		if (stopped || name == null || name.isBlank()) {
			return;
		}
		var key = name.replace("variable.", "v.").replace("temp.", "t.");
		if (key.startsWith("q.") || key.startsWith("query.")) {
			return;
		}
		if (!key.startsWith("v.") && !key.startsWith("t.")) {
			key = "v." + key;
		}
		var previous = parameters.remove(key);
		if (previous == null) {
			return;
		}
		try {
			rebasePose();
		} catch (RuntimeException | Error exception) {
			parameters.put(key, previous);
			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Failed to remove animation parameter; previous value retained: {}", name, exception);
		}
	}

	/// 批量写入参数只重建一次采样基线；无效项忽略，全部未变化时不触发重采样。
	public void setParameters(Map<String, Double> values) {
		if (stopped || values == null || values.isEmpty()) {
			return;
		}

		var previousParameters = new LinkedHashMap<>(parameters);
		boolean changed = false;
		for (var entry : values.entrySet()) {
			String name = entry.getKey();
			Double value = entry.getValue();
			if (name == null || value == null || !Double.isFinite(value)) {
				continue;
			}

			String parameter = name.replace("variable.", "v.").replace("temp.", "t.");
			if (parameter.startsWith("q.") || parameter.startsWith("query.")) {
				continue;
			}
			if (!parameter.startsWith("v.") && !parameter.startsWith("t.")) {
				parameter = "v." + parameter;
			}

			Double previous = parameters.put(parameter, value);
			if (previous == null || Double.compare(previous, value) != 0) {
				changed = true;
			}
		}
		if (!changed) {
			return;
		}

		try {
			rebasePose();
		} catch (RuntimeException | Error exception) {
			parameters.clear();
			parameters.putAll(previousParameters);
			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Failed to update animation parameters in bulk; previous values retained", exception);
		}
	}

	public Map<String, Double> parameters() {
		return Map.copyOf(parameters);
	}

	/// 行为状态改变采样参数后重建当前位置的根运动基线，不推进时间或重放动作。
	/// 采样失败保留原姿态；行为自己的状态由调用方恢复或交由播放异常处理终止。
	public void rebasePose() {
		if (stopped) {
			return;
		}

		var sampled = sampleResult(timeSeconds, 0, new LinkedHashMap<>(parameters));
		var consumed = consumeRootChannels(sampled.pose());
		var overrides = consumeOverrideRootChannels(sampled.overrides());
		rawPose = sampled.pose();
		poseOverrides = overrides;
		pose = consumed;
	}

	public void setSpeed(double value) {
		if (stopped || !Double.isFinite(value) || value < 0) {
			return;
		}

		speed = value;
	}

	/// 技能持有的播放可保持末帧，由技能完成或取消显式停止；默认仍按片段结束。
	public void setAutomaticStop(boolean value) {
		automaticStop = value;
		if (!value) {
			finishPending = false;
		}
	}

	/// 播完一次片段后停止，允许技能将停末帧片段作为一次性表现释放。
	public void stopAfterFirstPass() {
		stopAfterFirstPass = true;
		automaticStop = true;
	}

	public void setPaused(boolean value) {
		paused = value;
	}

	/// 显式跳转不重放历史动作，也不把时间差补为实际位移。
	public void seek(double seconds) {
		if (stopped || !Double.isFinite(seconds) || seconds < 0) {
			return;
		}

		double previousTime = timeSeconds;
		timeSeconds = seconds;

		try {
			var sampled = sampleResult(seconds, 0, new LinkedHashMap<>(parameters));
			var consumed = consumeRootChannels(sampled.pose());
			rawPose = sampled.pose();
			poseOverrides = consumeOverrideRootChannels(sampled.overrides());
			pose = consumed;
			finishPending = false;
			lastDeltaSeconds = 0;
			timelineRevision++;
			markVisualRevision();
		} catch (RuntimeException | Error exception) {
			timeSeconds = previousTime;
			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Failed to seek animation; previous playback position retained", exception);
		}
	}

	/// 修改生成本实例的新内容版本，不触碰数据包底稿或其他播放实例。
	public void editContent(Consumer<JsonObject> modelEdit, Consumer<JsonObject> animationEdit) {
		if (stopped || modelEdit == null || animationEdit == null) {
			return;
		}

		var previousContent = content;
		var previousSkeleton = skeleton;
		var previousClip = clip;

		try {
			var model = content.copyModelDefinition();
			var animation = content.copyAnimationDefinition();
			modelEdit.accept(model);
			animationEdit.accept(animation);
			var edited = LcAnimationContent.of(content.modelId(), content.animationId(), model, animation);
			installContent(LcGeckoResources.prepareServerContent(edited));
			var sampled = sampleResult(timeSeconds, 0, new LinkedHashMap<>(parameters));
			var consumed = consumeRootChannels(sampled.pose());
			rawPose = sampled.pose();
			poseOverrides = consumeOverrideRootChannels(sampled.overrides());
			pose = consumed;
			finishPending = false;
			timelineRevision++;
			markVisualRevision();
		} catch (RuntimeException | Error exception) {
			content = previousContent;
			skeleton = previousSkeleton;
			clip = previousClip;
			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Failed to change animation content; previous content retained", exception);
		}
	}

	public LcAnimationContext context() {
		var context = new LcAnimationContext(this, sampleTime(timeSeconds), lastDeltaSeconds, new LinkedHashMap<>(parameters));
		context.usePose(pose);
		return context;
	}

	public LcTransform boneTransform(String bone) {
		return skeleton.boneTransform(pose, bone, ownerTarget.transform());
	}

	public LcTransform locatorTransform(String bone, String locator) {
		return skeleton.locatorTransform(pose, bone, locator, ownerTarget.transform());
	}

	public void freezeForTicks(int ticks) {
		freezeUntilTick = level.getGameTime() + ticks;
	}

	private boolean clockPaused() {
		return paused || level.getGameTime() < freezeUntilTick;
	}

	public LcTransform sampleAnchor(double seconds, String bone, @Nullable String locator) {
		return LcTransform.fromMatrix(anchorMatrix(samplePose(seconds), bone, locator));
	}

	public LcSkeletalPose samplePose(double seconds) {
		return consumeRootChannels(sample(seconds, new LinkedHashMap<>(parameters)));
	}

	public Matrix4d anchorMatrix(LcSkeletalPose sampled, String bone, @Nullable String locator) {
		var root = ownerTarget.transform();
		return skeleton.anchorMatrix(sampled, bone, locator, root);
	}

	/// 仅此入口创建的绑定随本次播放释放；独立绑定不归动画所有。
	public LcAttachmentBinding attach(ILcTransformTarget target, ILcAttachmentAnchor anchor) {
		if (stopped || target.level() != level) {
			return LcAttachmentBinding.inactive(target, anchor);
		}

		var binding = LcAttachments.bind(target, anchor);
		attachments.removeIf(LcAttachmentBinding::isReleased);
		attachments.add(binding);
		return binding;
	}

	public void startActions() {
		long revision = timelineRevision;

		while (startedBehaviorCount < behaviors.size()) {
			if (stopped) {
				return;
			}

			var behavior = behaviors.get(startedBehaviorCount++);
			behavior.onStart(this);
		}

		if (stopped) {
			return;
		}

		if (!behaviors.isEmpty()) {
			rebasePose();
		}

		if (revision != timelineRevision) {
			return;
		}

		fireActions(-Double.MIN_VALUE, 0);
		logDebug(Event.SERVER_START);
	}

	public void advance() {
		try {
			advanceInternal();
		} catch (RuntimeException failure) {
			stop(LcAnimationTermination.UNAVAILABLE);
			Lobecorp.LOGGER.warn("Animation update failed; playback stopped: {}", id, failure);
		}
	}

	private void advanceInternal() {
		long tick = level.getGameTime();

		if (stopped || lastTick == tick) {
			return;
		}

		lastTick = tick;
		attachments.removeIf(LcAttachmentBinding::isReleased);

		if (!ownerTarget.isAvailable()) {
			stop(LcAnimationTermination.UNAVAILABLE);
			return;
		}

		if (visualRetirement) {
			double delta = clockPaused() ? 0 : speed / TICKS_PER_SECOND;
			timeSeconds = clip.looping() ? timeSeconds + delta
					: Math.min(timeSeconds + delta, clip.durationSeconds());
			return;
		}

		if (finishPending) {
			stop(LcAnimationTermination.FINISHED);
			return;
		}

		double delta = clockPaused() ? 0 : speed / TICKS_PER_SECOND;
		long revision = timelineRevision;
		var beforeTick = new LinkedHashMap<>(parameters);
		var tickContext = new LcAnimationContext(this, sampleTime(timeSeconds), delta, parameters);
		tickContext.usePose(pose);

		for (var action : definition.timeline().tickActions()) {
			action.accept(tickContext);

			if (stopped || revision != timelineRevision) {
				return;
			}
		}

		for (int index = 0; index < startedBehaviorCount; index++) {
			var behavior = behaviors.get(index);
			behavior.onTick(tickContext);

			if (stopped || revision != timelineRevision) {
				return;
			}
		}

		delta = clockPaused() ? 0 : speed / TICKS_PER_SECOND;
		double previousTime = timeSeconds;
		var beforeSampling = new LinkedHashMap<>(parameters);
		var previousPose = beforeTick.equals(parameters) ? rawPose
				: sample(previousTime, new LinkedHashMap<>(beforeSampling));
		timeSeconds = clip.looping() ? timeSeconds + delta
				: Math.clamp(timeSeconds + delta, previousTime, Math.max(previousTime, clip.durationSeconds()));
		lastDeltaSeconds = timeSeconds - previousTime;
		var sampled = sampleResult(timeSeconds, lastDeltaSeconds, parameters);
		rawPose = sampled.pose();
		poseOverrides = consumeOverrideRootChannels(sampled.overrides());
		applyRootMotion(previousPose, previousTime, beforeSampling);

		if (stopped || revision != timelineRevision) {
			return;
		}

		pose = consumeRootChannels(rawPose);
		fireActions(previousTime, timeSeconds);

		if (!stopped && revision == timelineRevision) {
			finishPending = automaticStop && (stopAfterFirstPass || !clip.looping() && !clip.holdsLastFrame())
					&& timeSeconds >= clip.durationSeconds();
		}
	}

	public void stop() {
		stop(LcAnimationTermination.STOPPED);
	}

	public void retireVisual() {
		if (stopped || visualRetirement) {
			return;
		}

		visualRetirement = true;
		visualRetirementTick = level.getGameTime();
		termination = LcAnimationTermination.STOPPED;
		timelineRevision++;
		releaseBehaviors();
	}

	public void stop(LcAnimationTermination reason) {
		if (stopped) {
			return;
		}

		if (reason == null || reason == LcAnimationTermination.NONE) {
			reason = LcAnimationTermination.STOPPED;
		}

		stopped = true;
		termination = reason;
		stoppedTick = level.getGameTime();
		timelineRevision++;
		logDebug(Event.SERVER_STOP);
		if (!visualRetirement) {
			releaseBehaviors();
		}
	}

	private void releaseBehaviors() {
		LcAttachments.releaseWriter(level, ownerTarget.identity(), this);
		attachments.forEach(LcAttachmentBinding::release);
		attachments.clear();
		for (var action : definition.timeline().stopActions()) {
			try {
				action.accept(this);
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.warn("Animation stop callback failed: {}", id, exception);
			}
		}

		for (int index = 0; index < startedBehaviorCount; index++) {
			var behavior = behaviors.get(index);

			try {
				behavior.onStop(this);
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.warn("Failed to stop animation behavior: {}", id, exception);
			}
		}
	}

	private void logDebug(Event event) {
		if (LcAnimationDebugUtil.isEnabled()) {
			LcAnimationDebugUtil.state(event, id, sourceEntity == null ? -1 : sourceEntity.getId(), definitionId,
					content, playbackRevision, timeSeconds, stopped, termination, playerPolicy);
		}
	}

	public LcAnimationSnapshot snapshot() {
		LcRootMotion root = definition.rootMotion();
		return new LcAnimationSnapshot(id, sourceEntity == null ? -1 : sourceEntity.getId(), definitionId, content,
				definition.animationName(), timeSeconds, speed, clockPaused(), stopped, pose, context().snapshotParameters(),
				ownerTarget.transform(), root == null ? null : root.bone(),
				root == null ? Set.of() : root.axes(), playerPolicy, level.getGameTime(), playbackRevision,
				startedTick, stoppedTick, termination, poseOverrides, visualRetirement, visualRetirementTick, itemTracks,
				sourceEntity != null && ownerTarget.getClass() == EntityAnimationTarget.class && ownerTarget.identity() == sourceEntity);
	}

	private void installContent(LcAnimationContent next) {
		LcSkeleton nextSkeleton = definition.skeleton(next);
		LcAnimationClip nextClip = definition.clip(next);
		LcRootMotion root = definition.rootMotion();

		if (root != null) {
			nextSkeleton.boneTransform(LcSkeletalPose.empty(), root.bone(), LcTransform.identity());

			if (nextSkeleton.bones().get(root.bone()).parent() != null) {
				throw new IllegalArgumentException(ROOT_REQUIRED);
			}
		}

		content = next;
		skeleton = nextSkeleton;
		clip = nextClip;
	}

	private LcSkeletalPose sample(double seconds, Map<String, Double> variables) {
		return sampleResult(seconds, 0, variables).pose();
	}

	private SampleResult sampleResult(double seconds, double delta, Map<String, Double> variables) {
		return sampleResult(seconds, sampleTime(seconds), delta, variables);
	}

	private SampleResult sampleResult(double seconds, double time, double delta, Map<String, Double> variables) {
		var context = new LcAnimationContext(this, time, delta, variables);
		LcSkeletalPose sampled = definition.samplePose(context, clip.sample(time, context), seconds, Map.copyOf(variables),
				name -> LcGeckoResources.serverAnimation(content, name));
		var ownedBones = new LinkedHashSet<String>();

		for (var behavior : behaviors) {
			context.usePose(sampled);
			sampled = Objects.requireNonNull(behavior.modifyPose(context, sampled));
			var declaredBones = behavior.ownedBones();
			ownedBones.addAll(declaredBones == null ? sampled.bones().keySet() : declaredBones);
		}

		return new SampleResult(sampled, absoluteOverrides(ownedBones, sampled));
	}

	private LcSkeletalPose consumeOverrideRootChannels(LcSkeletalPose sampled) {
		var root = definition.rootMotion();
		return root != null && sampled.bones().containsKey(root.bone()) ? consumeRootChannels(sampled) : sampled;
	}

	private void markVisualRevision() {
		playbackRevision++;
		startedTick = level.getGameTime();
	}

	private double sampleTime(double seconds) {
		double duration = clip.durationSeconds();
		return clip.looping() && duration > 0 ? seconds % duration : Math.min(seconds, duration);
	}

	private void applyRootMotion(LcSkeletalPose previousPose, double previousTime, Map<String, Double> variables) {
		LcRootMotion root = definition.rootMotion();

		if (root == null) {
			return;
		}

		Vec3 delta = rawPose.get(root.bone()).position().subtract(previousPose.get(root.bone()).position());
		double duration = clip.durationSeconds();

		if (clip.looping() && duration > 0) {
			double cycles = Math.floor(timeSeconds / duration) - Math.floor(previousTime / duration);

			if (cycles != 0) {
				Vec3 start = sample(0, new LinkedHashMap<>(variables)).get(root.bone()).position();
				Vec3 end = sampleResult(duration, duration, 0, new LinkedHashMap<>(variables))
						.pose().get(root.bone()).position();
				delta = delta.add(end.subtract(start).scale(cycles));
			}
		}

		delta = selectAxes(delta, root.axes());

		if (root.localSpace()) {
			LcTransform world = ownerTarget.transform();
			var vector = new Vector3d(delta.x * world.scale().x, delta.y * world.scale().y, delta.z * world.scale().z);
			world.rotation().transform(vector);
			delta = new Vec3(vector.x, vector.y, vector.z);
		}

		root.executor().move(this, delta);
	}

	private LcSkeletalPose consumeRootChannels(LcSkeletalPose sampled) {
		LcRootMotion root = definition.rootMotion();

		if (root == null) {
			return sampled;
		}

		LcTransform value = sampled.get(root.bone());
		Vec3 position = value.position().subtract(selectAxes(value.position(), root.axes()));
		var bones = new LinkedHashMap<>(sampled.bones());
		bones.put(root.bone(), new LcTransform(position, value.rotation(), value.scale()));
		return new LcSkeletalPose(bones, sampled.eulerRotations());
	}

	private void fireActions(double previousTime, double currentTime) {
		double duration = clip.durationSeconds();
		long firstCycle = clip.looping() && duration > 0 ? Math.max(0, (long) Math.floor(previousTime / duration)) : 0;
		long lastCycle = clip.looping() && duration > 0 ? (long) Math.floor(currentTime / duration) : 0;

		long revision = timelineRevision;

		for (long cycle = firstCycle; cycle <= lastCycle; cycle++) {
			for (var action : definition.timeline().actions()) {
				double timestamp = cycle * duration + action.seconds();

				if (timestamp > previousTime && timestamp <= currentTime) {
					if (stopped || revision != timelineRevision) {
						return;
					}

					action.action().accept(this);
				}
			}

			if (cycle == lastCycle) {
				break;
			}
		}
	}

	private record SampleResult(LcSkeletalPose pose, LcSkeletalPose overrides) {
	}
}
