package org.unitego.lobecorp.mixin.minecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.LcControllerBlendType;
import org.unitego.lobecorp.animation.player.LcPlayerItemTransform;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.animation.LcClientAnimationResources;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime;
import org.unitego.lobecorp.registry.animation.CannedEnkephalinAnimationDefinitions;
import org.unitego.lobecorp.registry.world.item.FoodItems;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.component.equipment.WeaponHeldAnimations;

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

		var frame = LcPlayerAnimationRuntime.frame(avatar);
		if (frame == null) {
			return;
		}

		var weaponTransform = LcTransform.identity();
		for (var layer : frame.layers()) {
			var definition = layer.frame().snapshot().definitionId();
			boolean right = arm == HumanoidArm.RIGHT;
			String bone = right ? "right_item" : "left_item";
			boolean canned = stack.is(FoodItems.CANNED_ENKEPHALIN.get())
					&& definition.equals((right ? CannedEnkephalinAnimationDefinitions.RIGHT : CannedEnkephalinAnimationDefinitions.LEFT).id());
			if (canned || usesWeaponTrack(stack, definition, arm) && layer.policy().includesBone(bone)
					&& layer.pose().bones().containsKey(bone)) {
				var transform = layer.pose().get(bone);
				if (canned) {
					poses.translate(transform.position().x, transform.position().y, transform.position().z);
					poses.mulPose(transform.rotation());
					poses.scale((float) transform.scale().x, (float) transform.scale().y, (float) transform.scale().z);
					return;
				} else {
					var target = LcPlayerItemTransform.correction(
							LcClientAnimationResources.skeleton(layer.frame().snapshot().content()),
							layer.pose(), bone, !right);
					double weight = layer.frame().weight();
					weaponTransform = layer.policy().transitions().blendType() == LcControllerBlendType.ADDITIVE
							? weaponTransform.compose(LcTransform.identity().interpolate(target, weight))
							: weaponTransform.interpolate(target, weight);
				}
			}
		}
		poses.mulPose(new Matrix4f(weaponTransform.matrix()));
	}

	private static boolean usesWeaponTrack(ItemStack stack, net.minecraft.resources.Identifier definition, HumanoidArm arm) {
		if (!(stack.getItem() instanceof IEgoWeapon weapon) || !definition.getNamespace().equals(Lobecorp.NAMESPACE)) {
			return false;
		}
		var held = weapon.component(WeaponHeldAnimations.class).orElse(null);
		if (held != null && held.contains(definition)) {
			return held.animates(definition, arm);
		}

		var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (!item.getNamespace().equals(Lobecorp.NAMESPACE)) {
			return false;
		}
		String path = switch (item.getPath()) {
			case "life_for_a_daredevil_weapon" -> "life_for_a_daredevil";
			case "solemn_lament_black_weapon", "solemn_lament_white_weapon" -> "solemn_lament";
			case "in_the_name_of_love_and_hate_weapon" -> "love_and_hate";
			case "magic_bullet_weapon" -> "magic_bullet";
			default -> null;
		};
		return path != null && definition.getPath().startsWith("equipment/" + path + "/");
	}
}
