package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;

public record SpiritDamageReductionComponent(float multiplier) implements ICurioComponent {
	@Override
	public float resourceDamage(LivingEntity wearer, LcDamageType type, float damage, float current) {
		return type == LcDamageType.SPIRIT ? damage * multiplier : damage;
	}
}
