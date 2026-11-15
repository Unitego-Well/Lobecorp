package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;

public record HurtRecoveryComponent(float ratio) implements IWeaponComponent {
	public HurtRecoveryComponent {
		if (!Float.isFinite(ratio) || ratio < 0 || ratio > 1) {
			throw new IllegalArgumentException("Invalid hurt recovery ratio");
		}
	}

	public void health(LivingEntity owner, float lost) {
		if (owner.isAlive() && lost > 0) {
			owner.heal(lost * ratio);
		}
	}

	public void resource(LivingEntity owner, LcDamageType type, float lost) {
		if (!owner.isAlive() || lost <= 0) {
			return;
		}
		if (type == LcDamageType.SPIRIT) {
			owner.lobecorp$healRationality(lost * ratio);
		} else if (type == LcDamageType.THE_SOUL) {
			owner.lobecorp$healTheSoul(lost * ratio);
		}
	}
}
