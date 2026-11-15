package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;

public record LowHealthDamageComponent(float threshold, boolean inclusive, float multiplier)
		implements IWeaponDamageComponent {
	public boolean active(LivingEntity owner) {
		float boundary = owner.getMaxHealth() * threshold;
		return inclusive ? owner.getHealth() <= boundary : owner.getHealth() < boundary;
	}

	@Override
	public float modify(LivingEntity owner, float amount) {
		return active(owner) ? amount * multiplier : amount;
	}
}
