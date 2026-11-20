package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;

public interface IWeaponAttackTrigger extends IWeaponComponent {
	void attack(LivingEntity owner);
}
