package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public record HuntingComponent(int extensionTicks, int minimumCap) implements IWeaponHitComponent {
	@Override
	public void hit(LivingEntity owner, LivingEntity target, float actual) {
		var effect = owner.getEffect(EgoEquipmentEffects.RED_EYES_HUNTING);
		if (effect == null) {
			return;
		}
		int duration = Math.clamp(effect.getDuration() + extensionTicks, 0, Math.max(effect.getDuration(), minimumCap));
		owner.addEffect(new MobEffectInstance(EgoEquipmentEffects.RED_EYES_HUNTING, duration, effect.getAmplifier()));
	}
}
