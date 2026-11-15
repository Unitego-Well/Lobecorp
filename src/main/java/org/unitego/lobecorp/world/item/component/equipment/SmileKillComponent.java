package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public record SmileKillComponent() implements IWeaponKillComponent {
	@Override
	public void killed(LivingEntity owner, LivingEntity target) {
		var state = owner.getData(LcAttachmentTypes.EGO_EQUIPMENT)
				.killed(owner.level().getOverworldClockTime() / 24000);
		owner.setData(LcAttachmentTypes.EGO_EQUIPMENT, state);
		owner.addEffect(new MobEffectInstance(EgoEquipmentEffects.SMILE_REWARD, -1, state.smileKills() - 1, false, false, false));
	}
}
