package org.unitego.lobecorp.mixin.bench;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.bench.HordeDrawCapture;
import org.unitego.lobecorp.client.horde.HordeDepthPyramid;

@Mixin(value = HordeDepthPyramid.class, remap = false)
public class HordeIterationDepthMixin {
	@Inject(method = "prepare", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/systems/RenderPass;draw(II)V", shift = At.Shift.AFTER))
	private void lobecorp$iterationDepth(CallbackInfo ci, @Local(name = "physicalWidth") int width,
	                                     @Local(name = "physicalHeight") int height, @Local(name = "updatedWidth") int updatedWidth,
	                                     @Local(name = "updatedHeight") int updatedHeight) {
		var capture = HordeDrawCapture.active();
		if (capture != null) {
			capture.iteration().depth(width, height, updatedWidth, updatedHeight);
		}
	}
}
