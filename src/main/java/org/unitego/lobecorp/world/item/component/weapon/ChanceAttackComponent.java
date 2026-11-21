package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;

import java.util.List;

public record ChanceAttackComponent(float chance, List<DamageRoll> strikes,
                                    List<LcDamageType> specialChannels) implements IWeaponPattern {
	public ChanceAttackComponent {
		if (!Float.isFinite(chance) || chance <= 0 || chance > 1 || strikes.isEmpty()) {
			throw new IllegalArgumentException("Invalid chance attack");
		}
		strikes = List.copyOf(strikes);
		specialChannels = List.copyOf(specialChannels);
	}

	@Override
	public WeaponAttackPlan plan(LivingEntity owner, float damage, List<LcDamageType> channels) {
		if (owner.getRandom().nextFloat() >= chance) {
			return new WeaponAttackPlan(List.of(damage), channels);
		}
		return new WeaponAttackPlan(strikes.stream().map(strike -> strike.roll(owner.getRandom())).toList(),
				specialChannels.isEmpty() ? channels : specialChannels);
	}
}
