package org.unitego.lobecorp.world.containment.work;

import java.util.function.BooleanSupplier;

public class WorkClock {
	private static final double ROUNDING_TOLERANCE = 1.0e-9;
	private int duration;
	private int ticksAtCurrentSpeed;
	private double previousProgress;
	private boolean paused;

	public WorkClock(int duration) {
		this.duration = duration;
	}

	public void advance(boolean valid) {
		advance(valid, duration);
	}

	public void advance(boolean valid, int currentDuration) {
		paused = !valid;
		if (!valid) {
			return;
		}
		if (currentDuration != duration) {
			previousProgress = progress();
			ticksAtCurrentSpeed = 0;
			duration = currentDuration;
		}
		if (progress() < 1 - ROUNDING_TOLERANCE) {
			ticksAtCurrentSpeed++;
		}
	}

	public int elapsed() {
		return Math.min(duration, (int) Math.floor(previousProgress * duration + ROUNDING_TOLERANCE) + ticksAtCurrentSpeed);
	}

	public int duration() {
		return duration;
	}

	public boolean paused() {
		return paused;
	}

	public int boxesDue(int total) {
		if (previousProgress == 0) {
			return (int) ((long) ticksAtCurrentSpeed * total / duration);
		}
		return Math.min(total, (int) Math.floor(progress() * total + ROUNDING_TOLERANCE));
	}

	private double progress() {
		return previousProgress + (double) ticksAtCurrentSpeed / duration;
	}

	public int center(int index, int count) {
		return duration * (index + 1) / (count + 1);
	}

	public boolean inWindow(int index, int count, int ticksBefore, int ticksAfter) {
		int center = center(index, count);
		int elapsed = elapsed();
		return !paused && elapsed >= center - ticksBefore && elapsed < center + ticksAfter;
	}

	boolean tryInteract(int requested, int current, int count, BooleanSupplier action) {
		return !paused && requested >= 0 && requested < count && requested == current && action.getAsBoolean();
	}
}
