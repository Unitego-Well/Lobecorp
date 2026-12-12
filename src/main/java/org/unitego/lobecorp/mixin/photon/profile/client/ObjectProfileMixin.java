package org.unitego.lobecorp.mixin.photon.profile.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lowdragmc.photon.client.gameobject.FXObject;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.unitego.lobecorp.client.photon.performance.PhotonPerformanceOwnerUtil;
import org.unitego.lobecorp.client.photon.performance.PhotonPerformanceTraceUtil;
import org.unitego.lobecorp.client.photon.performance.PhotonPerformanceTraceUtil.Stage;

@Mixin(FXObject.class)
public abstract class ObjectProfileMixin {
	@WrapMethod(method = "tick")
	private void lobecorp$captureTick(Operation<Void> original) {
		if (!PhotonPerformanceTraceUtil.enabled(Stage.OBJECT_TICK)) {
			original.call();
			return;
		}
		long scope = PhotonPerformanceTraceUtil.begin(Stage.OBJECT_TICK, PhotonPerformanceOwnerUtil.object((FXObject) (Object) this));
		boolean completed = false;
		try {
			original.call();
			completed = true;
		} finally {
			PhotonPerformanceTraceUtil.end(scope, completed);
		}
	}

	@WrapMethod(method = "extractFrame(Lnet/minecraft/client/Camera;F)V")
	private void lobecorp$captureFrame(Camera camera, float partialTicks, Operation<Void> original) {
		if (!PhotonPerformanceTraceUtil.enabled(Stage.OBJECT_FRAME)) {
			original.call(camera, partialTicks);
			return;
		}
		long scope = PhotonPerformanceTraceUtil.begin(Stage.OBJECT_FRAME, PhotonPerformanceOwnerUtil.object((FXObject) (Object) this));
		boolean completed = false;
		try {
			original.call(camera, partialTicks);
			completed = true;
		} finally {
			PhotonPerformanceTraceUtil.end(scope, completed);
		}
	}

	@WrapMethod(method = "copy")
	private IFXObject lobecorp$captureCopy(boolean deep, Operation<IFXObject> original) {
		if (!PhotonPerformanceTraceUtil.enabled(Stage.FX_COPY)) {
			return original.call(deep);
		}
		long scope = PhotonPerformanceTraceUtil.begin(Stage.FX_COPY, PhotonPerformanceOwnerUtil.object((FXObject) (Object) this));
		boolean completed = false;
		try {
			var result = original.call(deep);
			completed = true;
			return result;
		} finally {
			PhotonPerformanceTraceUtil.end(scope, completed);
		}
	}
}
