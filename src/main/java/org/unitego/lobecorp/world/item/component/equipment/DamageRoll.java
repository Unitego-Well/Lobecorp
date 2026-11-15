package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.util.RandomSource;

public record DamageRoll(float minimum, float maximum) {
	public DamageRoll {
		if (!Float.isFinite(minimum) || !Float.isFinite(maximum) || minimum < 0 || maximum < minimum) {
			throw new IllegalArgumentException("Invalid damage range");
		}
	}

	public static DamageRoll fixed(float damage) {
		return new DamageRoll(damage, damage);
	}

	public float roll(RandomSource random) {
		return minimum == maximum ? minimum : minimum + random.nextFloat() * (maximum - minimum);
	}
}
