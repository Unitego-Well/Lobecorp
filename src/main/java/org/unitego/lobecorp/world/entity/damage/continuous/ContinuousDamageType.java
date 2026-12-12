package org.unitego.lobecorp.world.entity.damage.continuous;

import net.minecraft.resources.Identifier;

/// 注册行为模板，不保存目标实体或本次伤害状态。
public abstract class ContinuousDamageType {
	private final float defaultDamage;
	private final int defaultInterval;

	protected ContinuousDamageType(float defaultDamage, int defaultInterval) {
		if (!Float.isFinite(defaultDamage) || defaultDamage < 0 || defaultInterval < 1) {
			throw new IllegalArgumentException("Invalid continuous damage defaults");
		}

		this.defaultDamage = defaultDamage;
		this.defaultInterval = defaultInterval;
	}

	public float defaultDamage() {
		return defaultDamage;
	}

	public int defaultInterval() {
		return defaultInterval;
	}

	public abstract boolean periodic();

	public boolean accepts(DamageTypeStack stack, Identifier action, String detail) {
		return !periodic() && stack.schedule().rules().stream().anyMatch(rule -> rule.matches(action, detail));
	}
}
