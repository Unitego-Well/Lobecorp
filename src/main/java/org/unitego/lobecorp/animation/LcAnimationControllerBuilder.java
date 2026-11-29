package org.unitego.lobecorp.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationController.AnimationStateHandler;
import com.geckolib.animation.RawAnimation;

import java.util.Set;

/// 按项目的遮罩、混合与过渡规则构建 GeckoLib 动画控制器。
public class LcAnimationControllerBuilder<T extends GeoAnimatable> {
	private final AnimationController<T> controller;
	private final LcAnimationControllerTransitions<T> transitions;

	public LcAnimationControllerBuilder(String name, int transitionTicks, AnimationStateHandler<T> stateHandler) {
		this.controller = new AnimationController<>(name, transitionTicks, stateHandler);
		this.transitions = LcAnimationControllerTransitions.of(this.controller);
	}

	public LcAnimationControllerBuilder<T> blendType(LcControllerBlendType blendType) {
		this.transitions.lobecorp$setBlendType(blendType);
		return this;
	}

	public LcAnimationControllerBuilder<T> boneMask(LcBoneMask mask) {
		LcAnimationControllerMask.of(controller).lobecorp$addMask(mask);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeInTicks(int ticks) {
		this.transitions.lobecorp$setFadeInTicks(ticks);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeOutTicks(int ticks) {
		this.transitions.lobecorp$setFadeOutTicks(ticks);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeInTransitionMode(LcTransitionMode mode) {
		this.transitions.lobecorp$setFadeInTransitionMode(mode);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeOutTransitionMode(LcTransitionMode mode) {
		this.transitions.lobecorp$setFadeOutTransitionMode(mode);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeInRotationTransitionMode(LcRotationTransitionMode mode) {
		this.transitions.lobecorp$setFadeInRotationTransitionMode(mode);
		return this;
	}

	public LcAnimationControllerBuilder<T> fadeOutRotationTransitionMode(LcRotationTransitionMode mode) {
		this.transitions.lobecorp$setFadeOutRotationTransitionMode(mode);
		return this;
	}

	public LcAnimationControllerBuilder<T> animationTransitionMode(LcTransitionMode mode) {
		this.transitions.lobecorp$setAnimationTransitionMode(mode);
		return this;
	}

	public LcAnimationControllerBuilder<T> rotationTransitionMode(LcRotationTransitionMode mode) {
		this.transitions.lobecorp$setRotationTransitionMode(mode);
		return this;
	}

	/// 将淡入、淡出与层内动画切换的旋转过渡统一设为最短路径。
	public LcAnimationControllerBuilder<T> shortestRotationTransitions() {
		this.transitions.lobecorp$setFadeInRotationTransitionMode(LcRotationTransitionMode.SHORTEST_PATH);
		this.transitions.lobecorp$setFadeOutRotationTransitionMode(LcRotationTransitionMode.SHORTEST_PATH);
		this.transitions.lobecorp$setRotationTransitionMode(LcRotationTransitionMode.SHORTEST_PATH);
		return this;
	}

	public LcAnimationControllerBuilder<T> triggerableAnim(String name, RawAnimation animation) {
		this.controller.triggerableAnim(name, animation);
		return this;
	}

	/// 标记移动片段；移动片段之间切换时继续采样退场动画并按固定时长交叉过渡。
	public LcAnimationControllerBuilder<T> movement(int transitionTicks, RawAnimation... animations) {
		this.transitions.lobecorp$setMovementTransition(transitionTicks, Set.of(animations));
		return this;
	}

	public AnimationController<T> build() {
		return this.controller;
	}
}
