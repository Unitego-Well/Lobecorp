package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

public final class SpiritLossRefundComponent implements ICurioComponent {
	private static final AttributeModifier SPEED = new AttributeModifier(
			Lobecorp.id("harmony_speed"), 0.10, AttributeModifier.Operation.ADD_VALUE);
	private static final int SPEED_TICKS = 60;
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
		var attribute = wearer.getAttribute(Attributes.ATTACK_SPEED);
		if (attribute != null) {
			attribute.addOrUpdateTransientModifier(SPEED);
			wearer.setData(LcAttachmentTypes.HARMONY_SPEED_UNTIL, wearer.level().getGameTime() + SPEED_TICKS);
		}
	}

	@Override
	public void refreshEquipment(LivingEntity wearer) {
		tick(wearer);
	}

	@Override
	public void tick(LivingEntity wearer) {
		var until = wearer.getExistingDataOrNull(LcAttachmentTypes.HARMONY_SPEED_UNTIL);
		if (until == null || wearer.level().getGameTime() >= until) {
			unequip(wearer);
		}
	}

	@Override
	public void unequip(LivingEntity wearer) {
		var attribute = wearer.getAttribute(Attributes.ATTACK_SPEED);
		if (attribute != null) {
			attribute.removeModifier(SPEED.id());
		}
		wearer.removeData(LcAttachmentTypes.HARMONY_SPEED_UNTIL);
	}
}
