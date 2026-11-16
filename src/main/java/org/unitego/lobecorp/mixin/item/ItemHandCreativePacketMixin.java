package org.unitego.lobecorp.mixin.item;

import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(ServerGamePacketListenerImpl.class)
public class ItemHandCreativePacketMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleSetCreativeModeSlot", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z"), cancellable = true)
	private void lobecorp$validateCreativeHand(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo callback) {
		if (packet.slotNum() >= 1 && packet.slotNum() < player.inventoryMenu.slots.size()
				&& !ItemHands.canPlace(player.inventoryMenu.getSlot(packet.slotNum()), packet.itemStack())) {
			player.inventoryMenu.broadcastFullState();
			callback.cancel();
		}
	}
}
