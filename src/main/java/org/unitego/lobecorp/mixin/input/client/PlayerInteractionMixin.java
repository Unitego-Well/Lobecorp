package org.unitego.lobecorp.mixin.input.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.visual.input.PlayerInteractionControl;
import org.unitego.lobecorp.client.item.equipment.EgoEquipmentClient;
import org.unitego.lobecorp.world.entity.skill.equipment.AimedWeaponSkill;

@Mixin(Minecraft.class)
public class PlayerInteractionMixin {
	@Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockInteraction(CallbackInfo callback) {
		var minecraft = Minecraft.getInstance();
		if (!PlayerInteractionControl.keyboardBlocked()) {
			if (minecraft.player != null && minecraft.player.isUsingItem()
					&& AimedWeaponSkill.usesAimControls(minecraft.player.getUseItem()) && minecraft.options.keyUse.isDown()) {
				while (minecraft.options.keyAttack.consumeClick()) {
					EgoEquipmentClient.attack();
				}
			}
			return;
		}
		KeyMapping.releaseAll();
		if (minecraft.player != null && minecraft.gameMode != null) {
			if (minecraft.player.isUsingItem()) {
				minecraft.gameMode.releaseUsingItem(minecraft.player);
			}
			minecraft.gameMode.stopDestroyBlock();
		}
		callback.cancel();
	}
}
