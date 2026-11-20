package org.unitego.lobecorp.mixin.bench;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.client.bench.HordeDrawCapture;
import org.unitego.lobecorp.client.horde.HordeLodSelection;

@Mixin(value = HordeLodSelection.class, remap = false)
public class HordeIterationLodMixin {
	@ModifyExpressionValue(method = "select(Lcom/mojang/blaze3d/textures/GpuTextureView;II[ILorg/joml/Matrix4fc;FLcom/mojang/blaze3d/textures/GpuTextureView;ZZ)V", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lorg/unitego/lobecorp/client/horde/HordeRenderPolicy;selectedScatter()Z"))
	private boolean lobecorp$iterationSelection(boolean scatter, @Local(argsOnly = true, name = "count") int count) {
		var capture = HordeDrawCapture.active();
		if (capture != null) {
			capture.iteration().selected(scatter ? HordeLodSelection.CAPACITY : count);
		}
		return scatter;
	}
}
