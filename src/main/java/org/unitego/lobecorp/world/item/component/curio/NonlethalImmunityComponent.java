package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;

/// 当前资源不耗尽时进行免伤判定；员工恐慌系统尚缺，不能据此宣称恐慌资格已实现。
public record NonlethalImmunityComponent(float chance) implements ICurioComponent {
	public boolean avoids(LivingEntity wearer, float damage, float current) {
		return damage > 0 && damage < current && wearer.getRandom().nextFloat() < chance;
	}

	@Override
	public float resourceDamage(LivingEntity wearer, LcDamageType type, float damage, float current) {
		return avoids(wearer, damage, current) ? 0 : damage;
	}

	@Override
	public boolean avoidsHealthDamage(LivingEntity wearer, float damage) {
		return avoids(wearer, damage, wearer.getHealth());
	}
}
