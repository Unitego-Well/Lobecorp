package org.unitego.lobecorp.world.entity.damage;

public record SoulType(double healthLossMultiplier, int weaknessAmplifier) {
	public SoulType {
		if (!Double.isFinite(healthLossMultiplier) || healthLossMultiplier < 0
				|| weaknessAmplifier < -1) {
			throw new IllegalArgumentException("灵魂损失的生命上限倍率须为有限非负数，虚弱等级不得小于 -1");
		}
	}

	public double healthPenaltyRatio(float current, float maximum) {
		if (!Float.isFinite(current) || !Float.isFinite(maximum) || maximum <= 0) {
			return 0;
		}

		double remaining = Math.clamp((double) current / maximum, 0, 1);
		return Math.clamp((1 - remaining) * healthLossMultiplier, 0, 1);
	}
}
