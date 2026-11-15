package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;

public interface IWeaponHitComponent extends IWeaponComponent {
	void hit(LivingEntity owner, LivingEntity target, float actual);
}
