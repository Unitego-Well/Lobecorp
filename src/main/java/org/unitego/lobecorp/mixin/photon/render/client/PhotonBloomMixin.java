package org.unitego.lobecorp.mixin.photon.render.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lowdragmc.photon.client.render.PhotonBloom;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.unitego.lobecorp.client.photon.playback.PhotonBloomContributions;
import org.unitego.lobecorp.client.photon.render.PhotonIrisPipelineAccess;

@Mixin(PhotonBloom.class)
public class PhotonBloomMixin {
	@WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	private float lobecorp$composeIntensity(Double configured, Operation<Float> original, GpuTextureView targetColor) {
		return PhotonBloomContributions.RENDER.intensity(targetColor, original.call(configured));
	}

	@WrapMethod(method = "fullscreenPass")
	private static void lobecorp$captureBloomPass(RenderPipeline pipeline, GpuTextureView target,
	                                              GpuTextureView input, GpuBufferSlice params,
	                                              Operation<Void> original) {
		if (PhotonIrisPipelineAccess.isPhotonPipeline(pipeline)) {
			PhotonIrisPipelineAccess.drawFullscreen(() -> original.call(pipeline, target, input, params));
		} else {
			original.call(pipeline, target, input, params);
		}
	}
}
