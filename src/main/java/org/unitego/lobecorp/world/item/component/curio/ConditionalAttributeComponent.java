package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

/// 临时联动属性在条件失效和卸下时移除；精神上限改变后沿用资源系统的比例更新规则。
public record ConditionalAttributeComponent(CurioEquipmentCondition condition, Holder<Attribute> attribute,
                                            Identifier modifierId, double amount) implements ICurioComponent {
	@Override
	public void refreshEquipment(LivingEntity wearer) {
		var instance = wearer.getAttribute(attribute);
		if (instance == null) {
			return;
		}

		var previous = instance.getModifier(modifierId);
		if (condition.matches(wearer, wearer.getMainHandItem())) {
			if (previous == null || previous.amount() != amount) {
				instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, amount, AttributeModifier.Operation.ADD_VALUE));
				refreshResources(wearer);
			}
		} else if (previous != null) {
			instance.removeModifier(modifierId);
			refreshResources(wearer);
		}
	}

	@Override
	public void unequip(LivingEntity wearer) {
		var instance = wearer.getAttribute(attribute);
		if (instance != null && instance.getModifier(modifierId) != null) {
			instance.removeModifier(modifierId);
			refreshResources(wearer);
		}
	}

	private void refreshResources(LivingEntity wearer) {
		if (attribute.equals(LcAttributes.MAX_RATIONALITY)) {
			LcDamageUtil.refreshResources(wearer);
		}
	}
}
