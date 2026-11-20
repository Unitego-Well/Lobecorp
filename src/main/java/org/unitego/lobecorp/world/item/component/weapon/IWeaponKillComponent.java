package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;

public interface IWeaponKillComponent extends IWeaponComponent {
	void killed(LivingEntity owner, LivingEntity target);
}
