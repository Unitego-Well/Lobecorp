package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;

/// 结算时按全套护甲条件将精神损耗转为恢复，不改写精神承伤属性。
public record SpiritAbsorptionComponent(CurioEquipmentCondition condition) implements ICurioComponent {
	@Override
	public float transformResourceDamage(LivingEntity wearer, LcDamageType type, float damage) {
		return type == LcDamageType.SPIRIT && condition.matches(wearer, wearer.getMainHandItem())
				? -damage : damage;
	}
}
