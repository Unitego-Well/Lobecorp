package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.item.equipment.armor.IArmorSuit;

import java.util.function.Supplier;

public record CurioEquipmentCondition(@Nullable Supplier<? extends Item> weapon, @Nullable IArmorSuit suit) {
	public boolean matches(LivingEntity wearer, ItemStack weapon) {
		if (this.weapon != null && !weapon.is(this.weapon.get())) {
			return false;
		}
		return suit == null || suit.matches(wearer);
	}
}
