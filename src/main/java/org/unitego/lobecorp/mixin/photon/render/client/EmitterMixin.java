package org.unitego.lobecorp.mixin.photon.render.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.DrawJob;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.photon.render.PhotonOcclusionUtil;
import org.unitego.lobecorp.client.photon.render.PhotonViewDepthSortUtil;

import java.util.List;


@Mixin(Emitter.class)
public abstract class EmitterMixin {
	@Unique
	private static final String LOBECORP_CPU_GROUP = "bakeGroup(Lcom/lowdragmc/photon/client/render/PhotonViewSettings;Ljava/util/List;Lnet/minecraft/client/Camera;FLcom/lowdragmc/photon/client/gameobject/emitter/data/RendererSetting$Runtime;Lcom/mojang/blaze3d/vertex/VertexFormat$Mode;Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$GeometryBaker;Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$CpuRecordSource;Z)V";
	@Unique
	private static final String LOBECORP_INSTANCE_GROUP = "bakeInstancedGroup(Lcom/lowdragmc/photon/client/render/PhotonViewSettings;Ljava/util/List;Lnet/minecraft/client/Camera;Lcom/lowdragmc/photon/client/gameobject/emitter/data/RendererSetting$Runtime;Lcom/lowdragmc/photon/client/gameobject/emitter/data/AdditionalGPUDataSetting;Lcom/lowdragmc/photon/client/render/PhotonPipelines$InstancedVariant;Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$BaseMesh;IILorg/joml/Vector3f;Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$InstanceFiller;Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$InstancedOptions;)Z";
	@Unique
	private static final String LOBECORP_INSTANCE_MULTI_MESH = "bakeInstancedMultiMesh(Lcom/lowdragmc/photon/client/render/PhotonViewSettings;Ljava/util/List;Lnet/minecraft/client/Camera;Lcom/lowdragmc/photon/client/gameobject/emitter/data/RendererSetting$Runtime;Lcom/lowdragmc/photon/client/gameobject/emitter/data/AdditionalGPUDataSetting;[Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$SubMesh;[I[ILcom/lowdragmc/photon/client/gameobject/emitter/Emitter$InstancedOptions;)Z";

	@Inject(method = LOBECORP_CPU_GROUP, at = @At("HEAD"))
	private void lobecorp$startCpuBatch(CallbackInfo ci, @Local(argsOnly = true) List<DrawJob> out,
	                                    @Share("lobecorp$compatStart") LocalIntRef start) {
		start.set(out.size());
	}

	@Inject(method = {LOBECORP_INSTANCE_GROUP, LOBECORP_INSTANCE_MULTI_MESH}, at = @At("HEAD"))
	private void lobecorp$startInstanceBatch(CallbackInfoReturnable<Boolean> ci, @Local(argsOnly = true) List<DrawJob> out,
	                                         @Share("lobecorp$compatStart") LocalIntRef start) {
		start.set(out.size());
	}

	@Inject(method = LOBECORP_CPU_GROUP, at = @At("RETURN"))
	private void lobecorp$markCpuBatch(CallbackInfo ci, @Local(argsOnly = true) List<DrawJob> out,
	                                   @Local(argsOnly = true) Camera camera, @Local(argsOnly = true) RendererSetting.Runtime renderer,
	                                   @Share("lobecorp$compatStart") LocalIntRef start) {
		PhotonOcclusionUtil.mark(out, start.get(), renderer);
		PhotonViewDepthSortUtil.mark(out, start.get(), camera, (Emitter) (Object) this, renderer);
	}

	@Inject(method = {LOBECORP_INSTANCE_GROUP, LOBECORP_INSTANCE_MULTI_MESH}, at = @At("RETURN"))
	private void lobecorp$markInstanceBatch(CallbackInfoReturnable<Boolean> ci, @Local(argsOnly = true) List<DrawJob> out,
	                                        @Local(argsOnly = true) Camera camera, @Local(argsOnly = true) RendererSetting.Runtime renderer,
	                                        @Share("lobecorp$compatStart") LocalIntRef start) {
		PhotonOcclusionUtil.mark(out, start.get(), renderer);
		PhotonViewDepthSortUtil.mark(out, start.get(), camera, (Emitter) (Object) this, renderer);
	}
}
