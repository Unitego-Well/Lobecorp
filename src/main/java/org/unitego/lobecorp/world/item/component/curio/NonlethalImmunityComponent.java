package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;

public final class NonlethalImmunityComponent implements ICurioComponent {
	private final float chance;

	public NonlethalImmunityComponent(float chance) {
		this.chance = chance;
	}

	public boolean avoids(LivingEntity wearer, float damage, float current) {
		return damage > 0 && damage < current && wearer.getRandom().nextFloat() < chance;
	}

	@Override
	public float resourceDamage(LivingEntity wearer, LcDamageType type, float damage, float current) {
		if (type == LcDamageType.SPIRIT) {
			boolean panicking = ResourceBreakUtil.state(wearer).panicBroken();
			return damage > 0 && !panicking
					&& !ResourceBreakUtil.willTriggerPanic(panicking, current - damage, LcDamageUtil.getMaxRationality(wearer))
					&& wearer.getRandom().nextFloat() < chance ? 0 : damage;
		}

		return avoids(wearer, damage, current) ? 0 : damage;
	}

	@Override
	public boolean avoidsHealthDamage(LivingEntity wearer, float damage) {
		return avoids(wearer, damage, wearer.getHealth());
	}
}
