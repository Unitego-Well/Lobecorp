package org.unitego.lobecorp.mixin.minecraft.client;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.visual.camera.AttackFacingClient;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityFacingMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void lobecorp$applyAttackFacing(LivingEntity entity, LivingEntityRenderState state,
	                                        float partialTick, CallbackInfo callback) {
		AttackFacingClient.applyModel(entity, state, partialTick);
	}
}
