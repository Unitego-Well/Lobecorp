package org.unitego.lobecorp.animation.runtime;

public class LcAnimationClock {
	public static double sampleTime(double anchoredSeconds, double anchoredTick, double renderTick,
	                                double speed, boolean paused) {
		return paused ? anchoredSeconds : anchoredSeconds
				+ Math.max(0, renderTick - anchoredTick) * speed / LcAnimationInstance.TICKS_PER_SECOND;
	}
}
