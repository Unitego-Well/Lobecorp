package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public record GoldRushComponent(float chance, int powerDuration, int costDuration) implements IWeaponAttackTrigger {
	@Override
	public void attack(LivingEntity owner) {
		if (owner.getRandom().nextFloat() < chance) {
			owner.addEffect(new MobEffectInstance(EgoEquipmentEffects.GOLD_RUSH_POWER, powerDuration, 0, false, false, false));
			owner.addEffect(new MobEffectInstance(EgoEquipmentEffects.GOLD_RUSH_COST, costDuration, 0, false, false, false));
		}
	}
}
