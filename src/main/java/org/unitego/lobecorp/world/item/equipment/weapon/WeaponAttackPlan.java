package org.unitego.lobecorp.world.item.equipment.weapon;

import org.unitego.lobecorp.api.LcDamageType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/// 一次攻击的伤害段与伤害类型；未指定类型时由武器声明补齐。
public record WeaponAttackPlan(List<Float> damage, List<LcDamageType> channels) {
	public WeaponAttackPlan {
		damage = List.copyOf(damage);
		channels = List.copyOf(channels);
		if (damage.isEmpty() || damage.stream().anyMatch(value -> !Float.isFinite(value) || value < 0)) {
			throw new IllegalArgumentException("Invalid attack damage sequence");
		}
	}

	public static Builder builder(float amount) {
		return new Builder(amount);
	}

	public float[] amounts() {
		float[] result = new float[damage.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = damage.get(i);
		}
		return result;
	}

	public static class Builder {
		private final float base;
		private List<Float> damage;
		private List<LcDamageType> channels = List.of();

		private Builder(float base) {
			this.base = base;
			damage = List.of(base);
		}

		public Builder channels(List<LcDamageType> channels) {
			this.channels = List.copyOf(channels);
			return this;
		}

		public Builder repeat(int count) {
			damage = Collections.nCopies(count, base);
			return this;
		}

		public Builder sequence(float... amounts) {
			damage = new ArrayList<>();
			for (float amount : amounts) {
				damage.add(amount);
			}
			return this;
		}

		public WeaponAttackPlan build() {
			return new WeaponAttackPlan(damage, channels);
		}
	}
}
