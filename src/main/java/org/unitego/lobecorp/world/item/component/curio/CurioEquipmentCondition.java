package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;

import java.util.List;

/// 武器使用稳定注册 ID，护甲使用套装 ID；空字符串表示不要求该项。
public record CurioEquipmentCondition(String weaponId, String suit) {
	public boolean matches(LivingEntity wearer, ItemStack weapon) {
		if (!weaponId.isEmpty() && !BuiltInRegistries.ITEM.getKey(weapon.getItem()).equals(Lobecorp.id(weaponId))) {
			return false;
		}
		if (!suit.isEmpty()) {
			for (var slot : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
				if (!(wearer.getItemBySlot(slot).getItem() instanceof EgoArmorItem armor) || !armor.suit().equals(suit)) {
					return false;
				}
			}
		}
		return true;
	}
}
