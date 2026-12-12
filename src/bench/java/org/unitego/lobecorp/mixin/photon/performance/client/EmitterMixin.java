package org.unitego.lobecorp.mixin.photon.performance.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter.InstancedOptions;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter.SubMesh;
import com.lowdragmc.photon.client.gameobject.emitter.data.AdditionalGPUDataSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.render.PhotonDrawOrder;
import com.lowdragmc.photon.client.render.PhotonPipelines;
import com.lowdragmc.photon.client.render.PhotonStage;
import com.lowdragmc.photon.client.render.PhotonViewSettings;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.CpuRecords;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.DrawJob;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.MaskWrite;
import com.lowdragmc.photon.client.render.portal.PortalPart;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.unitego.lobecorp.client.photon.performance.PhotonSubmissionDiagnostics;

import javax.annotation.Nullable;
import java.util.List;

@Mixin(Emitter.class)
public class EmitterMixin {
	@WrapMethod(method = "bakeJob")
	private void lobecorp$observeCpuSubmission(List<DrawJob> out, RenderType renderType, VertexFormat.Mode mode,
	                                           Camera camera, float partialTicks, PhotonStage stage, PhotonDrawOrder order,
	                                           @Nullable Vector3fc sortOrigin, boolean nearestFirst, @Coerce Object baker,
	                                           @Nullable MaskWrite mask, boolean backFacesFirst,
	                                           @Nullable CpuRecords records, @Nullable PortalPart portal, Operation<Void> original) {
		var submission = PhotonSubmissionDiagnostics.beginSubmission(false);

		if (submission == null) {
			original.call(out, renderType, mode, camera, partialTicks, stage, order, sortOrigin, nearestFirst,
					baker, mask, backFacesFirst, records, portal);
			return;
		}

		int start = out.size();
		boolean completed = false;

		try {
			original.call(out, renderType, mode, camera, partialTicks, stage, order, sortOrigin, nearestFirst,
					baker, mask, backFacesFirst, records, portal);
			completed = true;
		} finally {
			PhotonSubmissionDiagnostics.endSubmission(submission, out, start, completed);
		}
	}

	@WrapMethod(method = "bakeInstancedGroup(Lcom/lowdragmc/photon/client/render/PhotonViewSettings;Ljava/util/List;"
			+ "Lnet/minecraft/client/Camera;Lcom/lowdragmc/photon/client/gameobject/emitter/data/RendererSetting$Runtime;"
			+ "Lcom/lowdragmc/photon/client/gameobject/emitter/data/AdditionalGPUDataSetting;"
			+ "Lcom/lowdragmc/photon/client/render/PhotonPipelines$InstancedVariant;"
			+ "Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$BaseMesh;IILorg/joml/Vector3f;"
			+ "Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$InstanceFiller;"
			+ "Lcom/lowdragmc/photon/client/gameobject/emitter/Emitter$InstancedOptions;)Z")
	private boolean lobecorp$observeInstancedSubmission(PhotonViewSettings settings, List<DrawJob> out, Camera camera,
	                                                    RendererSetting.Runtime renderer, AdditionalGPUDataSetting setting,
	                                                    PhotonPipelines.InstancedVariant variant, @Coerce Object mesh,
	                                                    int instanceFloatCapacity, int pointFloatCapacity,
	                                                    Vector3f positionOffset, @Coerce Object filler, InstancedOptions options,
	                                                    Operation<Boolean> original) {
		if (!PhotonSubmissionDiagnostics.enabled()) {
			return original.call(settings, out, camera, renderer, setting, variant, mesh,
					instanceFloatCapacity, pointFloatCapacity, positionOffset, filler, options);
		}

		int start = out.size();

		try {
			return original.call(settings, out, camera, renderer, setting, variant, mesh,
					instanceFloatCapacity, pointFloatCapacity, positionOffset, filler, options);
		} finally {
			PhotonSubmissionDiagnostics.observeInstancedJobs(out, start, false);
		}
	}

	@WrapMethod(method = "bakeInstancedMultiMesh")
	private boolean lobecorp$observeMultiMeshSubmission(PhotonViewSettings settings, List<DrawJob> out, Camera camera,
	                                                     RendererSetting.Runtime renderer, AdditionalGPUDataSetting setting,
	                                                     @Nullable SubMesh[] subMeshes, int[] runs, int[] uvAnimMasks,
	                                                     InstancedOptions options, Operation<Boolean> original) {
		if (!PhotonSubmissionDiagnostics.enabled()) {
			return original.call(settings, out, camera, renderer, setting, subMeshes, runs, uvAnimMasks, options);
		}

		int start = out.size();
		try {
			return original.call(settings, out, camera, renderer, setting, subMeshes, runs, uvAnimMasks, options);
		} finally {
			PhotonSubmissionDiagnostics.observeInstancedJobs(out, start, true);
		}
	}
}
