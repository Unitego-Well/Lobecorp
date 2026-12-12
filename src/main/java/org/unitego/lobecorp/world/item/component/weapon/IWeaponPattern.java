package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;

import java.util.List;

public interface IWeaponPattern extends IWeaponComponent {
	WeaponAttackPlan plan(LivingEntity owner, float damage, List<LcDamageType> channels);

	default boolean followUpAmountsUseIncomingDamage() {
		return false;
	}
}
