package org.unitego.lobecorp.mixin.minecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime;
import org.unitego.lobecorp.client.animation.player.LcPlayerModelPose;
import org.unitego.lobecorp.registry.animation.CannedEnkephalinAnimationDefinitions;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.world.item.FoodItems;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.seedoflight.api.animation.player.LcPlayerItemTransform;

@Mixin(ItemInHandLayer.class)
public class ItemInHandLayerMixin {
	// 同时用于第三人称和项目的第一人称持物层，复用已冻结的玩家采样。
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void lobecorp$animateCan(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack,
	                                 HumanoidArm arm, PoseStack poses, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState avatar)) {
			return;
		}

		var bone = LcPlayerItemTransform.bone(arm);
		if (IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon) {
			var pose = avatar.getGeckolibData(LcDataTickets.PLAYER_COMPOSED_POSE);
			var itemPose = pose == null ? null : pose.parts().get(bone);
			if (itemPose != null) {
				poses.mulPose(new Matrix4f(LcPlayerModelPose.transform(itemPose).matrix()));
			}
			return;
		}

		var frame = LcPlayerAnimationRuntime.frame(avatar);
		if (frame == null || !stack.is(FoodItems.CANNED_ENKEPHALIN.get())) {
			return;
		}
		var definition = arm == HumanoidArm.RIGHT ? CannedEnkephalinAnimationDefinitions.RIGHT : CannedEnkephalinAnimationDefinitions.LEFT;
		for (var layer : frame.layers()) {
			if (layer.frame().snapshot().definitionId().equals(definition.id())) {
				var transform = layer.pose().get(bone);
				poses.translate(transform.position().x, transform.position().y, transform.position().z);
				poses.mulPose(transform.rotation());
				poses.scale((float) transform.scale().x, (float) transform.scale().y, (float) transform.scale().z);
				return;
			}
		}
	}
}
