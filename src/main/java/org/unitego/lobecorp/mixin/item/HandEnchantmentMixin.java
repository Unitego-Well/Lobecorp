package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentHelper.EnchantmentInSlotVisitor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(EnchantmentHelper.class)
public class HandEnchantmentMixin {
	@WrapWithCondition(method = {"runIterationOnEquipment", "doPostPiercingAttackEffects"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V"))
	private static boolean lobecorp$skipInactiveEnchantments(ItemStack piece, EquipmentSlot slot, LivingEntity owner,
	                                                         EnchantmentInSlotVisitor method) {
		return ItemHands.isSlotActive(owner, slot);
	}

	@WrapOperation(method = "getRandomItemWith", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack lobecorp$skipInactiveRandomEquipment(LivingEntity owner, EquipmentSlot slot, Operation<ItemStack> original) {
		return ItemHands.isSlotActive(owner, slot) ? original.call(owner, slot) : ItemStack.EMPTY;
	}
}
