package org.unitego.lobecorp.mixin.bench;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.bench.HordeDrawCapture;
import org.unitego.lobecorp.client.horde.HordeClient;
import org.unitego.lobecorp.client.horde.HordeGpuRenderer;
import org.unitego.lobecorp.client.horde.HordeLayerCulling;

import java.util.List;

@Mixin(value = HordeGpuRenderer.class, remap = false)
public class HordeDrawCaptureMixin {
	@WrapMethod(method = "drawPrepared")
	private static void lobecorp$measureDraw(List<HordeClient.Batch> source, Matrix4fc modelView, boolean reverse,
	                                         Operation<Void> original) {
		var capture = HordeDrawCapture.active();
		if (capture == null) {
			original.call(source, modelView, reverse);
			return;
		}

		long start = capture.beginDraw();
		try {
			original.call(source, modelView, reverse);
		} catch (RuntimeException | Error failure) {
			capture.endDraw(start, true);
			throw failure;
		}
		capture.endDraw(start, false);
	}

	@Inject(method = "drawGroup", at = @At("RETURN"))
	private static void lobecorp$submittedGroup(List<?> prepared, Matrix4fc modelView, boolean reverse,
	                                            GpuTextureView colorTarget, GpuTextureView depthTarget, CallbackInfo ci) {
		var capture = HordeDrawCapture.active();
		if (capture != null && capture.recordsFrames()) {
			long count = 0;
			for (var item : prepared) {
				var batch = (HordePreparedAccessor) item;
				if (batch.lobecorp$material() == -1) {
					count += batch.lobecorp$instanceCount();
				}
			}
			capture.submitted(count);
		}
	}

	@ModifyExpressionValue(method = "applyLayers", at = @At(value = "INVOKE",
			target = "Lorg/unitego/lobecorp/client/horde/HordeLayerCulling;select(Lorg/unitego/lobecorp/client/horde/HordeLayerCulling$Input;)Lorg/unitego/lobecorp/client/horde/HordeLayerCulling$Result;"))
	private static HordeLayerCulling.Result lobecorp$observedLayerSelection(HordeLayerCulling.Result result) {
		var capture = HordeDrawCapture.active();
		if (capture != null && capture.recordsFrames()) {
			capture.layerResult(result);
		}
		return result;
	}
}
