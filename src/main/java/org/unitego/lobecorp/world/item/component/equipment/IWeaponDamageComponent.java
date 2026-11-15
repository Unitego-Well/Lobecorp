package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;

public interface IWeaponDamageComponent extends IWeaponComponent {
	float modify(LivingEntity owner, float amount);
}
