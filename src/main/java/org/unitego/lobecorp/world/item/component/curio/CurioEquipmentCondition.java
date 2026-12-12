package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface CurioEquipmentCondition {
	boolean matches(LivingEntity wearer, ItemStack weapon);

	default CurioEquipmentCondition and(CurioEquipmentCondition other) {
		return (wearer, weapon) -> matches(wearer, weapon) && other.matches(wearer, weapon);
	}
}
