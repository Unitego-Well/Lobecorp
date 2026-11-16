package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(AbstractContainerMenu.class)
public class ItemHandMenuMixin {
	@Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
	private void lobecorp$validateHandSwap(int slotIndex, int button, ContainerInput input,
	                                      Player player, CallbackInfo callback) {
		var menu = (AbstractContainerMenu) (Object) this;
		if (input != ContainerInput.SWAP || slotIndex < 0 || slotIndex >= menu.slots.size()
				|| !Inventory.isHotbarSlot(button) && button != Inventory.SLOT_OFFHAND) {
			return;
		}

		var inventory = player.getInventory();
		var target = menu.slots.get(slotIndex);
		int targetIndex = target.container == inventory ? target.getSlotIndex() : Inventory.NOT_FOUND_INDEX;
		int mainIndex = inventory.getSelectedSlot();
		if (button != mainIndex && button != Inventory.SLOT_OFFHAND
				&& targetIndex != mainIndex && targetIndex != Inventory.SLOT_OFFHAND) {
			return;
		}

		var source = inventory.getItem(button);
		var destination = target.getItem();
		boolean split = !source.isEmpty() && source.getCount() > target.getMaxStackSize(source);
		var sourceAfter = source.isEmpty() || !split ? destination : source;
		var targetAfter = source;
		var main = button == mainIndex ? sourceAfter : player.getMainHandItem();
		var off = button == Inventory.SLOT_OFFHAND ? sourceAfter : player.getOffhandItem();
		if (targetIndex == mainIndex) {
			main = targetAfter;
		}
		if (targetIndex == Inventory.SLOT_OFFHAND) {
			off = targetAfter;
		}

		if (!ItemHands.canEquip(main, off)) {
			callback.cancel();
		}
	}

	@WrapOperation(method = "moveItemStackTo", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean lobecorp$validateHandMerge(ItemStack source, ItemStack destination, Operation<Boolean> original,
	                                          @Local Slot slot) {
		return ItemHands.canPlace(slot, source) && original.call(source, destination);
	}
}
