package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.egocurios.HarmonySpeed;

public final class SpiritLossRefundComponent implements ICurioComponent {
	@Override
	public void refreshEquipment(LivingEntity wearer) {
		tick(wearer);
	}

	@Override
	public void tick(LivingEntity wearer) {
		HarmonySpeed.update(wearer, false);
	}

	@Override
	public void unequip(LivingEntity wearer) {
		HarmonySpeed.update(wearer, true);
	}
}
