package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public record WeaponDamageBonusComponent(CurioEquipmentCondition condition, float addition,
                                         float multiplier) implements ICurioComponent {
	@Override
	public float weaponDamage(LivingEntity wearer, ItemStack weapon, float amount) {
		return condition.matches(wearer, weapon) ? (amount + addition) * multiplier : amount;
	}
}
