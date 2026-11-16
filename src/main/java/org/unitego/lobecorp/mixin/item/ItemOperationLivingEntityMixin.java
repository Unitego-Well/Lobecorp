package org.unitego.lobecorp.mixin.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;

@Mixin(LivingEntity.class)
public abstract class ItemOperationLivingEntityMixin {
	@Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockUnavailableHand(InteractionHand hand, CallbackInfo callback) {
		if ((Object) this instanceof Player player && !ItemHands.canUse(player, hand)) {
			callback.cancel();
		}
	}

	@Inject(method = "setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;Z)V",
			at = @At("HEAD"))
	private void lobecorp$invalidateReplacedSource(EquipmentSlot slot, ItemStack next, boolean insideTransaction,
	                                               CallbackInfo callback) {
		if (insideTransaction || (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
				|| !((Object) this instanceof Player player)) {
			return;
		}
		var previous = player.getItemBySlot(slot);
		var identity = previous.get(LcDataComponents.WEAPON_SOURCE_ID);
		if (previous == next || !previous.isEmpty() && !next.isEmpty() && previous.getItem() == next.getItem()
				&& identity != null && identity.equals(next.get(LcDataComponents.WEAPON_SOURCE_ID))) {
			return;
		}
		ItemOperations.invalidateSource(player, slot == EquipmentSlot.MAINHAND
				? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
	}
}
