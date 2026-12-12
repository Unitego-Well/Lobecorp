package org.unitego.lobecorp.client.render;

public interface VisualShrink {
	int DEFAULT_TICKS = 10;

	static double scale(double remainingTicks) {
		double progress = Math.clamp(remainingTicks / DEFAULT_TICKS, 0, 1);
		return progress * progress * (3 - 2 * progress);
	}
}
