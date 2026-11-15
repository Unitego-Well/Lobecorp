package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;

public record LifestealComponent(float ratio) implements IWeaponHitComponent {
	@Override
	public void hit(LivingEntity owner, LivingEntity target, float actual) {
		owner.heal(actual * ratio);
	}
}
