package org.unitego.lobecorp.mixin.photon.render.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.InstancedJob;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.unitego.lobecorp.client.photon.render.PhotonIrisPipelineAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lowdragmc.photon.client.postfx.runtime.PostEffectStack;
import com.lowdragmc.photon.client.render.PhotonBufferCache;
import com.lowdragmc.photon.client.render.PhotonDrawOrder;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.DrawJob;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.util.photon.render.PhotonOcclusionDrawUtil;
import org.unitego.lobecorp.client.photon.render.PhotonOcclusionUtil;
import org.unitego.lobecorp.client.photon.render.PhotonViewDepthSortUtil;

import java.util.List;
import java.util.function.Function;

@Mixin(PhotonWorldRenderState.class)
public abstract class PhotonWorldRenderStateMixin {
	/// 当前原生六参数drain在HDR目标就绪后建立第二个列表，遮挡预写沿用同一目标与原生上传缓存。
	@Unique
	private static final String LOBECORP_DRAIN = "drain(Ljava/util/List;ZLcom/lowdragmc/photon/client/postfx/runtime/PostEffectStack;ZZZ)V";

	@Inject(method = LOBECORP_DRAIN, at = @At(value = "NEW", target = "java/util/ArrayList", ordinal = 1))
	private static void lobecorp$writeOcclusion(List<DrawJob> jobs, boolean bloom, PostEffectStack stack,
	                                            boolean last, boolean layer, boolean opaqueDepth, CallbackInfo ci,
	                                            @Local(name = "cache") PhotonBufferCache cache,
	                                            @Local(name = "colorTexture") GpuTextureView color,
	                                            @Local(name = "depthTexture") GpuTextureView depth) {
		PhotonOcclusionDrawUtil.draw(jobs, cache, color, depth);
	}

	@WrapOperation(method = "lambda$drawRun$1", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/render/PhotonMaterialUniforms;sliceFor(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
	private static GpuBufferSlice lobecorp$sourceMaterial(RenderType type, Operation<GpuBufferSlice> original) {
		return original.call(PhotonOcclusionUtil.source(type));
	}

	@WrapOperation(method = LOBECORP_DRAIN, at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/render/PhotonDrawOrder;sort(Ljava/util/List;Ljava/util/function/Function;Ljava/util/function/Function;)V"))
	private static void lobecorp$sortByViewDepth(List<DrawJob> jobs, Function<? super DrawJob, PhotonDrawOrder> order,
	                                            Function<? super DrawJob, Object> batch, Operation<Void> original) {
		original.call(jobs, order, batch);
		PhotonViewDepthSortUtil.reorder(jobs);
	}

	@Inject(method = "endFrame", at = @At("TAIL"))
	private static void lobecorp$clearFrame(CallbackInfo ci) {
		PhotonOcclusionUtil.clearFrame();
		PhotonViewDepthSortUtil.clearFrame();
	}

	@WrapMethod(method = "drawRun")
	private static void lobecorp$drawMergedBatch(PhotonBufferCache cache, @Coerce Object run, RenderPipeline pipeline,
	                                             GpuTextureView color, GpuTextureView depth,
	                                             GpuTextureView sceneColor, GpuTextureView sceneDepth,
	                                             Operation<Void> original) {
		runDraw(pipeline, () -> original.call(cache, run, pipeline, color, depth, sceneColor, sceneDepth));
	}

	@WrapMethod(method = "drawInstancedJob")
	private static void lobecorp$drawInstancedBatch(InstancedJob job, RenderPipeline pipeline,
	                                                GpuTextureView color, GpuTextureView depth,
	                                                GpuTextureView sceneColor, GpuTextureView sceneDepth,
	                                                Operation<Void> original) {
		runDraw(pipeline, () -> original.call(job, pipeline, color, depth, sceneColor, sceneDepth));
	}

	@Unique
	private static void runDraw(RenderPipeline pipeline, Runnable draw) {
		if (PhotonIrisPipelineAccess.isPhotonPipeline(pipeline)) {
			PhotonIrisPipelineAccess.useNativePipeline(draw);
		} else {
			draw.run();
		}
	}
}
