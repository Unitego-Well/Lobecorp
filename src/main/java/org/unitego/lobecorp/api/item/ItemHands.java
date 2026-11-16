package org.unitego.lobecorp.api.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.item.component.equipment.ItemHandType;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public interface ItemHands {
	static @Nullable ItemHandType type(ItemStack stack) {
		return stack.getItem() instanceof IEgoWeapon weapon
				? weapon.component(ItemHandType.class).orElse(null) : null;
	}

	static boolean canEquip(ItemStack main, ItemStack off) {
		return off.isEmpty() || type(off) == null && type(main) != ItemHandType.SINGLE_HAND;
	}

	static boolean canEquip(Player player, InteractionHand hand, ItemStack candidate) {
		if (candidate.isEmpty()) {
			return true;
		}

		return hand == InteractionHand.MAIN_HAND
				? type(candidate) != ItemHandType.SINGLE_HAND || player.getOffhandItem().isEmpty()
				: type(candidate) == null && type(player.getMainHandItem()) != ItemHandType.SINGLE_HAND;
	}

	static boolean isOffhandBlocked(Player player) {
		return type(player.getMainHandItem()) == ItemHandType.SINGLE_HAND
				|| !player.getOffhandItem().isEmpty() && type(player.getOffhandItem()) != null;
	}

	static boolean canEquipInventorySlot(Inventory inventory, int slot, ItemStack candidate) {
		if (slot == inventory.getSelectedSlot()) {
			return canEquip(inventory.player, InteractionHand.MAIN_HAND, candidate);
		}
		if (slot == Inventory.SLOT_OFFHAND) {
			return canEquip(inventory.player, InteractionHand.OFF_HAND, candidate);
		}

		return true;
	}

	static boolean canPlace(Slot slot, ItemStack candidate) {
		return !(slot.container instanceof Inventory inventory)
				|| canEquipInventorySlot(inventory, slot.getSlotIndex(), candidate);
	}

	static boolean canUse(Player player, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND || !isOffhandBlocked(player);
	}
}
