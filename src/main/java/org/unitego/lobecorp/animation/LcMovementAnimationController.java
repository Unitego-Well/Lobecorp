package org.unitego.lobecorp.animation;

import net.minecraft.world.entity.LivingEntity;

/// 通用移动动画状态：只负责移动条件、播放速率与固定过渡时长，不绑定具体实体或动画片段。
public class LcMovementAnimationController {
	public static final int TRANSITION_TICKS = 2;
	private static final double SPEED_SMOOTHING = 0.4;
	private static final double START_SPEED = 0.01;
	private static final double STOP_SPEED = 0.005;
	private static final double BRAKE_SPEED = 0.02;
	private static final double BRAKE_RATIO = 0.6;
	private static final int BRAKE_RECOVERY_TICKS = 2;
	private static final double MAX_DISPLACEMENT_SQUARED = 64;
	private boolean moving;
	private boolean braking;
	private int steadyTicks;
	private double speed;
	private double previousSmoothedSpeed;
	private double previousSpeed;
	private long lastTick = Long.MIN_VALUE;

	public void update(LivingEntity entity, float partialTick) {
		updateMovement(displacement(entity), entity.tickCount);
		speed = entity.walkAnimation.speed(partialTick);
	}

	public void updateSmoothed(LivingEntity entity) {
		updateSmoothed(displacement(entity), entity.tickCount);
	}

	public void updateSmoothed(double actualSpeed, long tick) {
		if (updateMovement(actualSpeed, tick)) {
			previousSmoothedSpeed = speed;
			speed += (previousSpeed - speed) * SPEED_SMOOTHING;
		}
	}

	private boolean updateMovement(double actualSpeed, long tick) {
		if (tick == lastTick) {
			return false;
		}

		double value = Double.isFinite(actualSpeed) ? Math.max(0, actualSpeed) : 0;
		boolean consecutive = lastTick != Long.MIN_VALUE && tick == lastTick + 1;
		if (moving) {
			braking = consecutive && value > STOP_SPEED && value < BRAKE_SPEED && value <= previousSpeed * BRAKE_RATIO;
			moving = value > STOP_SPEED && !braking;
			steadyTicks = 0;
		} else {
			steadyTicks = braking && value > START_SPEED && value >= previousSpeed ? steadyTicks + 1 : 0;
			if (!consecutive || value <= STOP_SPEED || value >= BRAKE_SPEED || value * BRAKE_RATIO > previousSpeed
					|| steadyTicks >= BRAKE_RECOVERY_TICKS) {
				braking = false;
			}
			moving = value > START_SPEED && !braking;
		}
		previousSpeed = value;
		lastTick = tick;
		return true;
	}

	private static double displacement(LivingEntity entity) {
		if (!entity.isAlive() || entity.isPassenger()) {
			return 0;
		}

		double x = entity.getX() - entity.xo;
		double y = entity.getY() - entity.yo;
		double z = entity.getZ() - entity.zo;
		double horizontalSquared = x * x + z * z;
		return horizontalSquared + y * y > MAX_DISPLACEMENT_SQUARED ? 0 : Math.sqrt(horizontalSquared);
	}

	public boolean moving() {
		return moving;
	}

	public double speed() {
		return speed;
	}

	public double playbackSpeed(double referenceSpeed) {
		return referenceSpeed <= 0 ? 1 : speed / referenceSpeed;
	}

	public double playbackSpeed(double referenceSpeed, float partialTick) {
		return referenceSpeed <= 0 ? 1 : (previousSmoothedSpeed + (speed - previousSmoothedSpeed) * partialTick) / referenceSpeed;
	}

	public void reset() {
		moving = false;
		braking = false;
		steadyTicks = 0;
		speed = 0;
		previousSmoothedSpeed = 0;
		previousSpeed = 0;
		lastTick = Long.MIN_VALUE;
	}
}
