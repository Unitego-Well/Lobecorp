package org.unitego.lobecorp.mixin.item;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(Slot.class)
public class ItemHandSlotMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void lobecorp$validateHandSlot(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
		if (!ItemHands.canPlace((Slot) (Object) this, stack)) {
			callback.setReturnValue(false);
		}
	}
}
