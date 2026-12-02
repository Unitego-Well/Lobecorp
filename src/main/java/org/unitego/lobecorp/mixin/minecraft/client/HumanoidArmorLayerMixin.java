package org.unitego.lobecorp.mixin.minecraft.client;

import com.geckolib.constant.DataTickets;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.animation.LcEquipmentPose;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.client.entity.RegisterRenderStateModifiers;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin extends RenderLayer<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
	protected HumanoidArmorLayerMixin(RenderLayerParent<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> parent) {
		super(parent);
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
