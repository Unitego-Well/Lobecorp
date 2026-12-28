package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.operation.IItemOperations;

@Mixin(AbstractContainerMenu.class)
public abstract class ItemOperationMenuMixin {
	@Shadow private @Nullable ContainerSynchronizer synchronizer;

	@WrapOperation(method = {"sendAllDataToRemote", "broadcastChanges"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$identifySourceBeforeSync(Slot slot, Operation<ItemStack> original) {
		var stack = original.call(slot);
		if (synchronizer != null && IItemOperations.source(stack.getItem()) instanceof IItemOperations && !stack.has(LcDataComponents.WEAPON_SOURCE_ID)) {
			int index = slot.getContainerSlot();
			if (index >= 0 && index < slot.container.getContainerSize() && slot.container.getItem(index) == stack) {
				ItemOperations.assignSourceIdentity(stack);
				slot.setChanged();
			}
		}

		return stack;
	}
}
