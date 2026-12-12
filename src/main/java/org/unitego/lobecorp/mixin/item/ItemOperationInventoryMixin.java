package org.unitego.lobecorp.mixin.item;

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
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;

@Mixin(Inventory.class)
public abstract class ItemOperationInventoryMixin {
	@Shadow
	private int selected;
	@Shadow
	@Final
	public Player player;

	@Inject(method = "setItem", at = @At("HEAD"))
	private void lobecorp$replaceHandSlot(int slot, ItemStack next, CallbackInfo callback) {
		if (slot == selected) {
			ItemOperations.replacingStack(player, InteractionHand.MAIN_HAND, next);
		} else if (slot == Inventory.SLOT_OFFHAND) {
			ItemOperations.replacingStack(player, InteractionHand.OFF_HAND, next);
		}
	}

	@Inject(method = "setSelectedItem", at = @At("HEAD"))
	private void lobecorp$replaceSelectedItem(ItemStack next, CallbackInfoReturnable<ItemStack> callback) {
		ItemOperations.replacingStack(player, InteractionHand.MAIN_HAND, next);
	}

	@Inject(method = "setSelectedSlot", at = @At("HEAD"), cancellable = true)
	private void lobecorp$invalidateSelectedSource(int nextSlot, CallbackInfo callback) {
		if (nextSlot != selected && EntityStateTypes.BLOCK_SLOT_SWITCH.resolve(player)) {
			callback.cancel();
			return;
		}
		if (nextSlot != selected && Inventory.isHotbarSlot(nextSlot)) {
			ItemOperations.invalidateSource(player, InteractionHand.MAIN_HAND);
		}
	}
}
