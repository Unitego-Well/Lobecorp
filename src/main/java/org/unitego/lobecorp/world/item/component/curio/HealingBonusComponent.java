package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;

public record HealingBonusComponent(float multiplier) implements ICurioComponent {
	@Override
	public float healing(LivingEntity wearer, float amount) {
		return amount * multiplier;
	}
}
