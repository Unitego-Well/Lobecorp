package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;

@Mixin(Inventory.class)
public abstract class ItemOperationInventoryMixin {
	@Shadow
	private int selected;
	@Shadow
	@Final
	public Player player;

	@Inject(method = "setSelectedSlot", at = @At("HEAD"), cancellable = true)
	private void lobecorp$invalidateSelectedSource(int nextSlot, CallbackInfo callback) {
		if (nextSlot != selected && Inventory.isHotbarSlot(nextSlot)
				&& !ItemHands.canEquip(player, InteractionHand.MAIN_HAND, player.getInventory().getItem(nextSlot))) {
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.connection.send(new ClientboundSetHeldSlotPacket(selected));
			}
			callback.cancel();
			return;
		}

		if (nextSlot != selected && EntityStateTypes.BLOCK_SLOT_SWITCH.resolve(player)) {
			callback.cancel();
			return;
		}
		if (nextSlot != selected && Inventory.isHotbarSlot(nextSlot)) {
			ItemOperations.invalidateSource(player, InteractionHand.MAIN_HAND);
		}
	}

	@Inject(method = "pickSlot", at = @At("HEAD"), cancellable = true)
	private void lobecorp$validatePickedSlot(int slot, CallbackInfo callback) {
		if (!ItemHands.canEquip(player, InteractionHand.MAIN_HAND, player.getInventory().getItem(slot))) {
			callback.cancel();
		}
	}

	@Inject(method = "addAndPickItem", at = @At("HEAD"), cancellable = true)
	private void lobecorp$validatePickedItem(ItemStack stack, CallbackInfo callback) {
		if (!ItemHands.canEquip(player, InteractionHand.MAIN_HAND, stack)) {
			callback.cancel();
		}
	}

	@WrapOperation(method = {"add(ILnet/minecraft/world/item/ItemStack;)Z",
			"addResource(Lnet/minecraft/world/item/ItemStack;)I",
			"placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;getFreeSlot()I"))
	private int lobecorp$findAllowedFreeSlot(Inventory inventory, Operation<Integer> original,
	                                        @Local(argsOnly = true) ItemStack stack) {
		int free = original.call(inventory);
		if (free < 0 || ItemHands.canEquipInventorySlot(inventory, free, stack)) {
			return free;
		}

		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (inventory.getItem(slot).isEmpty() && ItemHands.canEquipInventorySlot(inventory, slot, stack)) {
				return slot;
			}
		}
		return Inventory.NOT_FOUND_INDEX;
	}

	@Inject(method = "getSlotWithRemainingSpace", at = @At("RETURN"), cancellable = true)
	private void lobecorp$findAllowedMergeSlot(ItemStack stack, CallbackInfoReturnable<Integer> callback) {
		var inventory = player.getInventory();
		int selectedSlot = callback.getReturnValue();
		if (selectedSlot < 0 || ItemHands.canEquipInventorySlot(inventory, selectedSlot, stack)) {
			return;
		}

		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			var existing = inventory.getItem(slot);
			if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)
					&& existing.getCount() < inventory.getMaxStackSize(existing)
					&& ItemHands.canEquipInventorySlot(inventory, slot, stack)) {
				callback.setReturnValue(slot);
				return;
			}
		}
		callback.setReturnValue(Inventory.NOT_FOUND_INDEX);
	}
}
