package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

/// 结算时按全套护甲条件将精神损耗转为恢复，不改写精神承伤属性。
public record SpiritAbsorptionComponent(CurioEquipmentCondition condition) implements ICurioComponent {
	@Override
	public float transformResourceDamage(LivingEntity wearer, LcDamageType type, float damage) {
		return type == LcDamageType.SPIRIT && condition.matches(wearer, wearer.getMainHandItem())
				? -damage : damage;
	}

	@Override
	public void refreshEquipment(LivingEntity wearer) {
		clearPreviousModifier(wearer);
	}

	@Override
	public void unequip(LivingEntity wearer) {
		clearPreviousModifier(wearer);
	}

	/// 清理旧迁移实现遗留的负易伤修饰符。
	private static void clearPreviousModifier(LivingEntity wearer) {
		var attribute = wearer.getAttribute(LcAttributes.SPIRIT_VULNERABLE);
		if (attribute != null) {
			attribute.removeModifier(Lobecorp.id("equipment/da_capo_absorption"));
		}
	}
}
