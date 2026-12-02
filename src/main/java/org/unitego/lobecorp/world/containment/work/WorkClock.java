package org.unitego.lobecorp.world.containment.work;

import java.util.function.BooleanSupplier;

public class WorkClock {
	private final int duration;
	private int elapsed;
	private boolean paused;

	public WorkClock(int duration) {
		this.duration = duration;
	}

	public void advance(boolean valid) {
		paused = !valid;
		if (valid && elapsed < duration) {
			elapsed++;
		}
	}

	public int elapsed() {
		return elapsed;
	}

	public int duration() {
		return duration;
	}

	public boolean paused() {
		return paused;
	}

	public int boxesDue(int total) {
		return (int) ((long) elapsed * total / duration);
	}

	public int center(int index, int count) {
		return duration * (index + 1) / (count + 1);
	}

	public boolean inWindow(int index, int count, int ticksBefore, int ticksAfter) {
		int center = center(index, count);
		return !paused && elapsed >= center - ticksBefore && elapsed < center + ticksAfter;
	}

	boolean tryInteract(int requested, int current, int count, BooleanSupplier action) {
		return !paused && requested >= 0 && requested < count && requested == current && action.getAsBoolean();
	}
}
