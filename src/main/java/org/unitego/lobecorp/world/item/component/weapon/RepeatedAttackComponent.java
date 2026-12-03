package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;

import java.util.Collections;
import java.util.List;

public record RepeatedAttackComponent(int count) implements IWeaponPattern {
	public RepeatedAttackComponent {
		if (count < 1) {
			throw new IllegalArgumentException("Hit count must be positive");
		}
	}

	@Override
	public WeaponAttackPlan plan(LivingEntity owner, float damage, List<LcDamageType> channels) {
		return new WeaponAttackPlan(Collections.nCopies(count, damage), channels);
	}

	@Override
	public boolean followUpAmountsUseIncomingDamage() {
		return true;
	}
}
