package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(LivingEntity.class)
public abstract class ItemOperationLivingEntityMixin {
	@Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockUnavailableHand(InteractionHand hand, CallbackInfo callback) {
		if (!ItemHands.canUse((LivingEntity) (Object) this, hand)) {
			callback.cancel();
		}
	}

	@Inject(method = {"updatingUsingItem", "releaseUsingItem", "completeUsingItem"}, at = @At("HEAD"), cancellable = true)
	private void lobecorp$stopInactiveItemUse(CallbackInfo callback) {
		var owner = (LivingEntity) (Object) this;
		if (owner.isUsingItem() && !ItemHands.canUse(owner, owner.getUsedItemHand())) {
			owner.stopUsingItem();
			callback.cancel();
		}
	}

	@Inject(method = "getItemBlockingWith", at = @At("HEAD"), cancellable = true)
	private void lobecorp$skipInactiveBlocker(CallbackInfoReturnable<ItemStack> callback) {
		var owner = (LivingEntity) (Object) this;
		if (owner.isUsingItem() && !ItemHands.canUse(owner, owner.getUsedItemHand())) {
			callback.setReturnValue(null);
		}
	}

	@Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockInactiveAttack(EquipmentSlot weaponSlot, Entity target, float baseDamage, boolean dealsDamage,
	                                          boolean dealsKnockback, boolean dismounts, CallbackInfoReturnable<Boolean> callback) {
		if (!ItemHands.isSlotActive((LivingEntity) (Object) this, weaponSlot)) {
			callback.setReturnValue(false);
		}
	}

	@WrapOperation(method = "checkTotemDeathProtection", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$useActiveDeathProtection(LivingEntity owner, InteractionHand hand, Operation<ItemStack> original) {
		return ItemHands.canUse(owner, hand) ? original.call(owner, hand) : ItemStack.EMPTY;
	}

	@WrapOperation(method = "isHolding(Ljava/util/function/Predicate;)Z", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$ignoreInactiveHeldItem(LivingEntity owner, Operation<ItemStack> original) {
		return ItemHands.isOffhandBlocked(owner) ? ItemStack.EMPTY : original.call(owner);
	}

	@Inject(method = "setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;Z)V",
			at = @At("HEAD"))
	private void lobecorp$invalidateReplacedSource(EquipmentSlot slot, ItemStack next, boolean insideTransaction,
	                                               CallbackInfo callback) {
		if (insideTransaction || (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
				|| !((Object) this instanceof Player player)) {
			return;
		}
		ItemOperations.replacingStack(player, slot == EquipmentSlot.MAINHAND ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, next);
	}
}
