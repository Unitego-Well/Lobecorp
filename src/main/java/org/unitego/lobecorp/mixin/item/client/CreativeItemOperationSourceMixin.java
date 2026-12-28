package org.unitego.lobecorp.mixin.item.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.operation.IItemOperations;

@Mixin(MultiPlayerGameMode.class)
public abstract class CreativeItemOperationSourceMixin {
	@Inject(method = "handleCreativeModeItemAdd", at = @At("HEAD"))
	private void lobecorp$identifyCreativeSlot(ItemStack submitted, int slotIndex, CallbackInfo callback) {
		var player = Minecraft.getInstance().player;
		if (player == null || !player.hasInfiniteMaterials() || !(IItemOperations.source(submitted.getItem()) instanceof IItemOperations)
				|| submitted.has(LcDataComponents.WEAPON_SOURCE_ID) || slotIndex < 0 || slotIndex >= player.inventoryMenu.slots.size()) {
			return;
		}

		var slot = player.inventoryMenu.getSlot(slotIndex);
		var current = slot.getItem();
		if (slot.container == player.getInventory() && ItemStack.matches(current, submitted)) {
			ItemOperations.assignSourceIdentity(current);
			if (current != submitted) {
				submitted.set(LcDataComponents.WEAPON_SOURCE_ID, current.get(LcDataComponents.WEAPON_SOURCE_ID));
			}
		}
	}
}
