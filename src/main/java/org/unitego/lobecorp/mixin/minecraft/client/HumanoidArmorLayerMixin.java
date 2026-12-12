package org.unitego.lobecorp.mixin.minecraft.client;

import com.geckolib.constant.DataTickets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.animation.LcEquipmentPose;
import org.unitego.lobecorp.client.item.armor.EgoArmorRenderer;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.client.entity.RegisterRenderStateModifiers;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin extends RenderLayer<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
	protected HumanoidArmorLayerMixin(RenderLayerParent<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> parent) {
		super(parent);
	}

	@WrapOperation(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"))
	private void lobecorp$legacySuitPiece(HumanoidArmorLayer<?, ?, ?> layer, PoseStack poses, SubmitNodeCollector collector,
	                                     ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, Operation<Void> original) {
		var suit = state.getRenderData(RegisterRenderStateModifiers.RENDER_LEGACY_ARMOR_SUIT);
		if (suit != null) {
			var piece = switch (slot) {
				case CHEST -> suit.chestplate();
				case LEGS -> suit.leggings();
				case FEET -> suit.boots();
				default -> null;
			};
			if (piece != null) {
				var fallback = piece.get().getDefaultInstance();
				var type = state.isBaby && state.entityType != EntityType.ARMOR_STAND ? LayerType.HUMANOID_BABY
						: slot == EquipmentSlot.LEGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID;
				if (EgoArmorRenderer.canDrawLegacyPiece(fallback, type)) {
					stack = fallback;
				}
			}
		}
		original.call(layer, poses, collector, stack, slot, light, state);
	}

	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At("HEAD"), cancellable = true)
	private void lobecorp$equipmentPose(PoseStack poses, SubmitNodeCollector collector, int light,
	                                   HumanoidRenderState state, float yaw, float pitch, CallbackInfo callback) {
		if (Boolean.TRUE.equals(state.getRenderData(RegisterRenderStateModifiers.RENDER_EGO_ARMOR_SUIT))) {
			callback.cancel();
			return;
		}

		var slots = state.getGeckolibData(DataTickets.PER_SLOT_RENDER_DATA);
		if (slots == null || slots.isEmpty()) {
			return;
		}

		var pose = LcEquipmentPose.capture(getParentModel());
		slots.values().forEach(slot -> slot.addGeckolibData(LcDataTickets.EQUIPMENT_POSE, pose));
	}
}
