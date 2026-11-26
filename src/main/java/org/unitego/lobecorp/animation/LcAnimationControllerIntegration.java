package org.unitego.lobecorp.animation;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.ControllerRuntime;
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.MovementTrack;
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.RuntimeData;
import org.unitego.lobecorp.animation.LcAnimationPose.Pose;

import java.util.ArrayList;
import java.util.List;

import static org.unitego.lobecorp.animation.LcAnimationControllerRuntime.transitionProgress;

/// 将动画控制器的权重过渡与分层姿态应用到 GeckoLib 渲染结果。
public class LcAnimationControllerIntegration {
	/// 动画控制器运行数据在 GeckoLib 中使用的稳定标识。
	private static final String RUNTIME_DATA_ID = "lobecorp_animation_controller_runtime";
	/// 每个可动画实例独立保存的控制器运行数据票据。
	private static final DataTicket<RuntimeData> RUNTIME_DATA = DataTicket.create(RUNTIME_DATA_ID, RuntimeData.class);
	private static final double MIN_MOVEMENT_TRACK_WEIGHT = 1.0E-4;

	public static <R extends GeoRenderState> void apply(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {
		AnimatableManager<?> manager = renderPassInfo.renderState().getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
		if (manager == null) {
			return;
		}

		RuntimeData runtimeData = manager.getAnimatableData(RUNTIME_DATA);
		if (runtimeData == null) {
			runtimeData = new RuntimeData();
			manager.setAnimatableData(RUNTIME_DATA, runtimeData);
		}

		ControllerState[] controllerStates = renderPassInfo.renderState()
				.getOrDefaultGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES, new ControllerState[0]);
		double renderAge = renderPassInfo.renderState().getAnimatableAge();
		int stateIndex = 0;
		for (AnimationController<?> controller : manager.getAnimationControllers().values()) {
			ControllerRuntime controllerRuntime = runtimeData.controllers.computeIfAbsent(controller, _ -> new ControllerRuntime());
			LcAnimationControllerTransitions<?> transitions = LcAnimationControllerTransitions.of(controller);
			ControllerState state = controller.isAnimatingBones() && stateIndex < controllerStates.length
					? controllerStates[stateIndex++] : null;
			boolean stoppedAtAnimationEnd = state != null && controller.getPlayState() == PlayState.STOP
					&& state.animationPoint().hasFinished();
			boolean active = controller.isAnimatingBones() && state != null && !stoppedAtAnimationEnd;
			if (active) {
				applyActiveController(renderPassInfo, snapshots, controller, state, transitions, controllerRuntime, renderAge);
			} else if (controllerRuntime.initialized && controllerRuntime.weight > 0) {
				applyControllerExit(renderPassInfo, snapshots, controller, controllerRuntime, renderAge, transitions);
			} else if (controllerRuntime.initialized && controllerRuntime.weight == 0) {
				controllerRuntime.reset(transitions);
			}
		}
	}

	private static void applyControllerExit(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots, AnimationController<?> controller, ControllerRuntime controllerRuntime, double renderAge, LcAnimationControllerTransitions<?> transitions) {
		boolean movement = transitions.lobecorp$isMovementAnimation(controllerRuntime.rawAnimation)
				&& controllerRuntime.lastControllerState != null;
		if (!controllerRuntime.weightTransition || controllerRuntime.weightTarget != 0) {
			controllerRuntime.updateWeight(renderAge, transitions);
			controllerRuntime.controllerExiting = true;
			controllerRuntime.movementExit = movement;
			if (movement) {
				captureMovementSources(controllerRuntime, renderAge);
			}
			controllerRuntime.beginWeightTransition(0, renderAge, movement
					? transitions.lobecorp$getMovementTransitionTicks() : transitions.lobecorp$getFadeOutTicks(), transitions);
		}

		controllerRuntime.updateWeight(renderAge, transitions);
		Pose pose = movement && !controllerRuntime.movementSources.isEmpty()
				? movementSourcePose(renderPassInfo, controllerRuntime.lastControllerState, controller, transitions, controllerRuntime, renderAge)
				: controllerRuntime.lastPose;
		if (pose != null) {
			LcAnimationPose.applyPose(pose, controllerRuntime.weight * controllerRuntime.animationWeight,
					controllerRuntime.additive,
					transitions.lobecorp$getFadeOutRotationTransitionMode(), controller, snapshots,
					controllerRuntime.layerRotations, renderAge, ((LcBoneMaskState) (Object) controllerRuntime.lastControllerState).lobecorp$boneWeights());
		}
	}

	private static <R extends GeoRenderState> void applyActiveController(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots, AnimationController<?> controller, ControllerState state, LcAnimationControllerTransitions<?> transitions, ControllerRuntime controllerRuntime, double renderAge) {
		updateAnimationTransition(renderPassInfo, controller, state, transitions, controllerRuntime, renderAge);
		applyActivePose(renderPassInfo, snapshots, controller, state, transitions, controllerRuntime, renderAge);
	}

	private static <R extends GeoRenderState> void updateAnimationTransition(RenderPassInfo<R> renderPassInfo, AnimationController<?> controller, ControllerState state, LcAnimationControllerTransitions<?> transitions, ControllerRuntime controllerRuntime, double renderAge) {
		Pose targetPose = LcAnimationPose.createPose(renderPassInfo, state, controller, transitions.lobecorp$getBlendType());
		Animation animation = state.animationPoint().animation();
		RawAnimation rawAnimation = controller.getCurrentRawAnimation();
		int animationTriggerRevision = transitions.lobecorp$getAnimationTriggerRevision();
		boolean triggerChanged = controllerRuntime.animationTriggerRevision != animationTriggerRevision;
		boolean animationChanged = controllerRuntime.animation != animation || controllerRuntime.rawAnimation != rawAnimation
				|| triggerChanged;
		boolean movementChanged = animationChanged && !triggerChanged
				&& transitions.lobecorp$getMovementTransitionTicks() > 0
				&& transitions.lobecorp$isMovementAnimation(controllerRuntime.rawAnimation)
				&& transitions.lobecorp$isMovementAnimation(rawAnimation);
		boolean controllerWeightTransitioning = controllerRuntime.weightTransition;
		if (animationChanged) {
			controllerRuntime.animationRotations.clear();
			controllerRuntime.layerRotations.clear();
			if (!movementChanged) {
				controllerRuntime.movementSources = List.of();
				controllerRuntime.movementRotations.clear();
			}
		}
		if (movementChanged) {
			captureMovementSources(controllerRuntime, renderAge);
		}

		if (controllerRuntime.initialized && controllerRuntime.controllerExiting
				&& (animationChanged || controllerRuntime.movementExit)) {
			resumeExitingController(controllerRuntime, rawAnimation, animationChanged, renderAge, transitions);
		}

		if (!controllerRuntime.initialized) {
			initializeControllerRuntime(controllerRuntime, animation, rawAnimation, animationTriggerRevision,
					targetPose, renderAge, transitions);
		} else if (movementChanged) {
			beginMovementTransition(controllerRuntime, animation, rawAnimation, animationTriggerRevision,
					targetPose, renderAge, transitions);
		} else if (controllerRuntime.animationWeightFadingOut
				&& transitions.lobecorp$getAnimationTransitionMode() == LcTransitionMode.SEQUENTIAL) {
			controllerRuntime.animation = animation;
			controllerRuntime.rawAnimation = rawAnimation;
			controllerRuntime.animationTriggerRevision = animationTriggerRevision;
			controllerRuntime.pendingAnimation = animation;
			controllerRuntime.pendingRawAnimation = rawAnimation;
			controllerRuntime.pendingAnimationPose = targetPose;
		} else if ((triggerChanged || (controllerRuntime.animationWeightTransition && animationChanged))
				&& !controllerWeightTransitioning) {
			beginAnimationTransition(controllerRuntime, animation, rawAnimation, animationTriggerRevision,
					targetPose, renderAge, transitions);
		} else if (animationChanged && controllerRuntime.weightTransition) {
			double weightProgress = transitionProgress(renderAge, controllerRuntime.weightTransitionStart,
					controllerRuntime.weightTransitionTicks);
			int transitionTicks = (int) Math.ceil(controllerRuntime.weightTransitionTicks * (1 - weightProgress));
			startPoseTransition(controllerRuntime, animation, rawAnimation, animationTriggerRevision,
					targetPose, transitionTicks, renderAge, transitions);
		} else if (animationChanged) {
			startPoseTransition(controllerRuntime, animation, rawAnimation, animationTriggerRevision,
					targetPose, controller.getTransitionTicks(), renderAge, transitions);
		} else {
			controllerRuntime.pose = targetPose;
		}
	}

	private static void resumeExitingController(ControllerRuntime controllerRuntime, RawAnimation rawAnimation,
	                                            boolean animationChanged, double renderAge,
	                                            LcAnimationControllerTransitions<?> transitions) {
		controllerRuntime.updateWeight(renderAge, transitions);
		controllerRuntime.controllerExiting = false;
		controllerRuntime.movementExit = false;
		boolean movementResumed = transitions.lobecorp$isMovementAnimation(rawAnimation);
		controllerRuntime.beginWeightTransition(1, renderAge, movementResumed
				? transitions.lobecorp$getMovementTransitionTicks() : transitions.lobecorp$getFadeInTicks(), transitions);
		if (movementResumed && !animationChanged && !controllerRuntime.movementSources.isEmpty()) {
			controllerRuntime.animationTransition = true;
			controllerRuntime.animationTransitionStart = renderAge;
			controllerRuntime.animationTransitionTicks = transitions.lobecorp$getMovementTransitionTicks();
		}
	}

	private static void initializeControllerRuntime(ControllerRuntime controllerRuntime, Animation animation,
	                                                RawAnimation rawAnimation, int animationTriggerRevision,
	                                                Pose targetPose, double renderAge,
	                                                LcAnimationControllerTransitions<?> transitions) {
		boolean skipInitialFadeIn = !controllerRuntime.presented && transitions.lobecorp$isInitialFadeInSkipped();
		controllerRuntime.presented = true;
		controllerRuntime.initialized = true;
		controllerRuntime.weight = 0;
		controllerRuntime.controllerExiting = false;
		controllerRuntime.beginWeightTransition(1, renderAge,
				skipInitialFadeIn ? 0 : transitions.lobecorp$getFadeInTicks(), transitions);
		controllerRuntime.animation = animation;
		controllerRuntime.rawAnimation = rawAnimation;
		controllerRuntime.animationTriggerRevision = animationTriggerRevision;
		controllerRuntime.pose = targetPose;
		transitions.lobecorp$setAnimationTransitionPaused(false);
	}

	private static void beginMovementTransition(ControllerRuntime controllerRuntime, Animation animation,
	                                            RawAnimation rawAnimation, int animationTriggerRevision,
	                                            Pose targetPose, double renderAge,
	                                            LcAnimationControllerTransitions<?> transitions) {
		controllerRuntime.animation = animation;
		controllerRuntime.rawAnimation = rawAnimation;
		controllerRuntime.animationTriggerRevision = animationTriggerRevision;
		controllerRuntime.animationSource = controllerRuntime.lastPose;
		controllerRuntime.animationTransitionStart = renderAge;
		controllerRuntime.animationTransitionTicks = transitions.lobecorp$getMovementTransitionTicks();
		controllerRuntime.animationTransition = true;
		controllerRuntime.animationWeightFadingOut = false;
		controllerRuntime.animationWeightTransition = false;
		controllerRuntime.animationWeight = 1;
		controllerRuntime.pendingAnimation = null;
		controllerRuntime.pendingRawAnimation = null;
		controllerRuntime.pendingAnimationPose = null;
		controllerRuntime.pose = targetPose;
		transitions.lobecorp$setAnimationTransitionPaused(false);
	}

	private static void startPoseTransition(ControllerRuntime controllerRuntime, Animation animation,
	                                        RawAnimation rawAnimation, int animationTriggerRevision,
	                                        Pose targetPose, int transitionTicks, double renderAge,
	                                        LcAnimationControllerTransitions<?> transitions) {
		controllerRuntime.animation = animation;
		controllerRuntime.rawAnimation = rawAnimation;
		controllerRuntime.animationTriggerRevision = animationTriggerRevision;
		controllerRuntime.animationSource = controllerRuntime.lastPose != null
				? controllerRuntime.lastPose
				: controllerRuntime.pose;
		controllerRuntime.animationTransitionTicks = transitionTicks;
		controllerRuntime.animationTransition = transitionTicks > 0;
		controllerRuntime.animationTransitionStart = renderAge;
		controllerRuntime.pose = targetPose;
		transitions.lobecorp$setAnimationTransitionPaused(controllerRuntime.animationTransition
				&& transitions.lobecorp$getAnimationTransitionMode() == LcTransitionMode.SEQUENTIAL);
	}

	private static <R extends GeoRenderState> void applyActivePose(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots,
	                                                               AnimationController<?> controller, ControllerState state,
	                                                               LcAnimationControllerTransitions<?> transitions,
	                                                               ControllerRuntime controllerRuntime, double renderAge) {
		if (!controllerRuntime.controllerExiting && transitions.lobecorp$getFadeOutTransitionMode() == LcTransitionMode.OVERLAP
				&& shouldOverlapControllerExit(controller, transitions.lobecorp$getFadeOutTicks())) {
			controllerRuntime.controllerExiting = true;
			controllerRuntime.beginWeightTransition(0, renderAge, transitions.lobecorp$getFadeOutTicks(), transitions);
		}

		if (!controllerRuntime.weightTransition && controllerRuntime.weight < 1 && !controllerRuntime.controllerExiting) {
			controllerRuntime.beginWeightTransition(1, renderAge, transitions.lobecorp$getFadeInTicks(), transitions);
		}

		updateAnimationWeightTransition(controllerRuntime, renderAge, transitions);
		controllerRuntime.updateWeight(renderAge, transitions);
		double animationProgress = transitionProgress(renderAge, controllerRuntime.animationTransitionStart,
				controllerRuntime.animationTransitionTicks);
		Pose source = controllerRuntime.movementSources.isEmpty() ? controllerRuntime.animationSource
				: movementSourcePose(renderPassInfo, state, controller, transitions, controllerRuntime, renderAge);
		Pose pose = controllerRuntime.animationTransition
				? LcAnimationPose.blendPoses(source, controllerRuntime.pose, animationProgress,
				transitions.lobecorp$getRotationTransitionMode(), controllerRuntime.animationRotations, renderAge)
				: controllerRuntime.pose;
		if (controllerRuntime.animationTransition && animationProgress >= 1) {
			controllerRuntime.animationTransition = false;
			controllerRuntime.animationSource = null;
			controllerRuntime.movementSources = List.of();
			controllerRuntime.movementRotations.clear();
			controllerRuntime.animationRotations.clear();
			transitions.lobecorp$setAnimationTransitionPaused(false);
		} else if (!controllerRuntime.animationTransition) {
			controllerRuntime.movementSources = List.of();
		}

		controllerRuntime.lastPose = pose;
		controllerRuntime.lastAnimationPoint = state.animationPoint();
		controllerRuntime.lastControllerState = state;
		controllerRuntime.lastAnimationAge = renderAge;
		controllerRuntime.lastAnimationSpeed = controller.getAnimationSpeed();
		controllerRuntime.additive = transitions.lobecorp$getBlendType() == LcControllerBlendType.ADDITIVE;
		LcRotationTransitionMode weightRotationTransitionMode = controllerRuntime.weightTransition
				? controllerRuntime.weightTarget == 1
				? transitions.lobecorp$getFadeInRotationTransitionMode()
				: transitions.lobecorp$getFadeOutRotationTransitionMode()
				: controllerRuntime.animationWeightTransition
				? controllerRuntime.animationWeightTarget == 1
				? transitions.lobecorp$getFadeInRotationTransitionMode()
				: transitions.lobecorp$getFadeOutRotationTransitionMode()
				: transitions.lobecorp$getRotationTransitionMode();
		LcAnimationPose.applyPose(pose, controllerRuntime.weight * controllerRuntime.animationWeight,
				controllerRuntime.additive, weightRotationTransitionMode, controller, snapshots,
				controllerRuntime.layerRotations, renderAge, ((LcBoneMaskState) (Object) state).lobecorp$boneWeights());
	}

	private static void captureMovementSources(ControllerRuntime runtime, double renderAge) {
		if (runtime.lastAnimationPoint == null || runtime.lastControllerState == null) {
			return;
		}

		var sources = new ArrayList<MovementTrack>();
		double progress = runtime.animationTransition
				? transitionProgress(renderAge, runtime.animationTransitionStart, runtime.animationTransitionTicks) : 1;
		if (runtime.animationTransition && runtime.movementSources.isEmpty() && runtime.animationSource != null && progress < 1) {
			sources.add(new MovementTrack(null, runtime.animationSource, renderAge, 0, 1 - progress, null));
		}
		for (var source : runtime.movementSources) {
			double weight = source.weight() * (1 - progress);
			if (weight > MIN_MOVEMENT_TRACK_WEIGHT) {
				sources.add(new MovementTrack(source.point(), source.pose(), source.age(), source.speed(), weight, source.queries()));
			}
		}
		if (progress > 0) {
			sources.add(new MovementTrack(runtime.lastAnimationPoint, null, runtime.lastAnimationAge,
					runtime.lastAnimationSpeed, progress, runtime.lastControllerState.queryValues()));
		}
		runtime.movementSources = List.copyOf(sources);
	}

	private static Pose movementSourcePose(RenderPassInfo<?> renderPassInfo, ControllerState state,
	                                       AnimationController<?> controller, LcAnimationControllerTransitions<?> transitions,
	                                       ControllerRuntime runtime, double renderAge) {
		Pose result = null;
		double total = 0;
		for (var source : runtime.movementSources) {
			Pose sampled = source.pose();
			if (sampled == null && source.point() != null && source.queries() != null) {
				AnimationPoint previous = source.point();
				Animation animation = previous.animation();
				double elapsedTicks = Math.max(0, renderAge - source.age());
				double time = previous.animTime() + elapsedTicks / 20.0 * source.speed();
				LoopType loopType = previous.loopType() == LoopType.DEFAULT ? animation.loopType() : previous.loopType();
				time = loopType == LoopType.LOOP && animation.length() > 0
						? time % animation.length() : Math.min(time, animation.length());
				AnimationPoint point = AnimationPoint.createFor(animation, previous.easingOverride(), previous.loopType(), time);
				var queries = new Reference2DoubleOpenHashMap<>(source.queries());
				queries.putAll(state.queryValues());
				queries.put(MathParser.getVariableFor(MolangQueries.ANIM_TIME), time);
				var sample = new ControllerState(point, null, -1, 0, false, state.easingOverride(),
						renderPassInfo.renderState(), queries);
				sampled = LcAnimationPose.createPose(renderPassInfo, point, sample, controller, transitions.lobecorp$getBlendType());
			}
			if (sampled == null) {
				continue;
			}
			total += source.weight();
			result = result == null ? sampled : LcAnimationPose.blendPoses(result, sampled, source.weight() / total,
					transitions.lobecorp$getRotationTransitionMode(), runtime.movementRotations, renderAge);
		}
		return result == null ? runtime.animationSource : result;
	}

	private static void beginAnimationTransition(ControllerRuntime runtime, Animation animation, RawAnimation rawAnimation,
	                                             int animationTriggerRevision, Pose targetPose, double renderAge,
	                                             LcAnimationControllerTransitions<?> transitions) {
		if (transitions.lobecorp$getAnimationTransitionMode() == LcTransitionMode.OVERLAP) {
			runtime.animationSource = runtime.lastPose != null ? runtime.lastPose : runtime.pose;
			runtime.animation = animation;
			runtime.rawAnimation = rawAnimation;
			runtime.animationTriggerRevision = animationTriggerRevision;
			runtime.pose = targetPose;
			runtime.animationTransitionStart = renderAge;
			runtime.animationTransitionTicks = transitions.lobecorp$getFadeInTicks();
			runtime.animationTransition = runtime.animationTransitionTicks > 0;
			runtime.animationWeightFadingOut = false;
			runtime.animationWeightTransition = false;
			runtime.animationWeight = 1;
			runtime.pendingAnimation = null;
			runtime.pendingRawAnimation = null;
			runtime.pendingAnimationPose = null;
			transitions.lobecorp$setAnimationTransitionPaused(false);
			return;
		}

		runtime.pose = runtime.lastPose != null ? runtime.lastPose : runtime.pose;
		runtime.animationTransition = false;
		runtime.animationSource = null;
		runtime.animation = animation;
		runtime.rawAnimation = rawAnimation;
		runtime.animationTriggerRevision = animationTriggerRevision;
		runtime.pendingAnimation = animation;
		runtime.pendingRawAnimation = rawAnimation;
		runtime.pendingAnimationPose = targetPose;
		runtime.animationWeightFadingOut = true;
		runtime.beginAnimationWeightTransition(0, renderAge, transitions.lobecorp$getFadeOutTicks());
		transitions.lobecorp$setAnimationTransitionPaused(
				transitions.lobecorp$getAnimationTransitionMode() == LcTransitionMode.SEQUENTIAL);
	}

	private static void updateAnimationWeightTransition(ControllerRuntime runtime, double renderAge,
	                                                    LcAnimationControllerTransitions<?> transitions) {
		if (runtime.animationWeightTransition) {
			double progress = transitionProgress(renderAge, runtime.animationWeightTransitionStart,
					runtime.animationWeightTransitionTicks);
			runtime.animationWeight = runtime.animationWeightFrom
					+ (runtime.animationWeightTarget - runtime.animationWeightFrom) * progress;
			if (progress >= 1) {
				runtime.animationWeightTransition = false;
			}
		}

		if (!runtime.animationWeightTransition && runtime.animationWeightFadingOut) {
			runtime.animationWeightFadingOut = false;
			runtime.animation = runtime.pendingAnimation;
			runtime.rawAnimation = runtime.pendingRawAnimation;
			runtime.pose = runtime.pendingAnimationPose;
			runtime.animationWeight = 0;
			runtime.beginAnimationWeightTransition(1, renderAge, transitions.lobecorp$getFadeInTicks());
			transitions.lobecorp$setAnimationTransitionPaused(
					transitions.lobecorp$getAnimationTransitionMode() == LcTransitionMode.SEQUENTIAL);
		}

		if (!runtime.animationWeightTransition && runtime.pendingAnimationPose != null) {
			runtime.pendingAnimation = null;
			runtime.pendingRawAnimation = null;
			runtime.pendingAnimationPose = null;
			transitions.lobecorp$setAnimationTransitionPaused(false);
		}
	}

	private static boolean shouldOverlapControllerExit(AnimationController<?> controller, int fadeOutTicks) {
		if (fadeOutTicks <= 0 || controller.getTimeline() == null) {
			return false;
		}

		AnimationTimeline.Stage[] stages = controller.getTimeline().stages();
		if (stages.length == 0) {
			return false;
		}

		AnimationTimeline.Stage lastStage = stages[stages.length - 1];
		LoopType loopType = lastStage.loopType();
		if (loopType == LoopType.DEFAULT && lastStage.animation() != null) {
			loopType = lastStage.animation().loopType();
		}

		if (loopType != LoopType.PLAY_ONCE) {
			return false;
		}

		double remainingTime = controller.getTimeline().lastAnimationEndTime() - controller.getCurrentTimelineTime();
		return remainingTime >= 0 && remainingTime <= fadeOutTicks / 20d;
	}

}
