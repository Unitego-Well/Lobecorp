package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

public record SpiritLossRefundComponent(float fraction) implements ICurioComponent {
	@Override
	public void resourceChanged(LivingResourceChangeEvent event) {
		if (event.getEntity().level().isClientSide() || event.getDamageType() != LcDamageType.SPIRIT
				|| event.getSource() == null || event.getNewValue() >= event.getOldValue()) {
			return;
		}

		var wearer = event.getEntity();
		// 返还使用无伤害来源的资源写入，避免再次触发损失返还。
		LcDamageUtil.setRationality(wearer, LcDamageUtil.getRationality(wearer)
				+ (event.getOldValue() - event.getNewValue()) * fraction);
	}

	@Override
	public void refreshEquipment(LivingEntity wearer) {
		clearPreviousSpeed(wearer);
	}

	@Override
	public void unequip(LivingEntity wearer) {
		clearPreviousSpeed(wearer);
	}

	/// 清理由旧实现遗留的攻速效果；持续时间缺定义，不再授予此效果。
	private static void clearPreviousSpeed(LivingEntity wearer) {
		var attribute = wearer.getAttribute(Attributes.ATTACK_SPEED);
		if (attribute != null) {
			attribute.removeModifier(Lobecorp.id("harmony_speed"));
		}
		wearer.removeData(LcAttachmentTypes.HARMONY_SPEED_UNTIL);
	}
}
