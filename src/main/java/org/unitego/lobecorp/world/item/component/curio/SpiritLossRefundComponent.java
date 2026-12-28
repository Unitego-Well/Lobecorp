package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.egocurios.HarmonySpeed;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

public final class SpiritLossRefundComponent implements ICurioComponent {
	private final float fraction;

	public SpiritLossRefundComponent(float fraction) {
		this.fraction = fraction;
	}

	@Override
	public void resourceChanged(LivingResourceChangeEvent event) {
		if (event.getEntity().level().isClientSide() || event.getDamageType() != LcDamageType.SPIRIT
				|| event.getSource() == null || event.getNewValue() >= event.getOldValue()) {
			return;
		}

		var wearer = event.getEntity();
		LcDamageUtil.setRationality(wearer, LcDamageUtil.getRationality(wearer)
				+ (event.getOldValue() - event.getNewValue()) * fraction);
		HarmonySpeed.start(wearer);
	}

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
