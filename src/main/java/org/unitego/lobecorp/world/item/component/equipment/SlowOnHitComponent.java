package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public record SlowOnHitComponent(int duration) implements IWeaponHitComponent {
	@Override
	public void hit(LivingEntity owner, LivingEntity target, float actual) {
		target.addEffect(new MobEffectInstance(EgoEquipmentEffects.FROST_SLOW, duration, 0, false, false, false));
	}
}
