package org.unitego.lobecorp.api.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public interface ItemHands {
	static boolean isOffhandBlocked(LivingEntity owner) {
		return isMainHandOnly(owner.getMainHandItem()) || isMainHandOnly(owner.getOffhandItem());
	}

	static boolean canUse(LivingEntity owner, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND || !isOffhandBlocked(owner);
	}

	static boolean isSlotActive(LivingEntity owner, EquipmentSlot slot) {
		return slot != EquipmentSlot.OFFHAND || !isOffhandBlocked(owner);
	}

	private static boolean isMainHandOnly(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() instanceof IEgoWeapon weapon && !weapon.attackDefinition().allows(InteractionHand.OFF_HAND);
	}
}
