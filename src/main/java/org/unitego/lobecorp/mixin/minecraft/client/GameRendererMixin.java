package org.unitego.lobecorp.mixin.minecraft.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.unitego.lobecorp.client.photon.performance.PhotonFrameCapture;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@WrapMethod(method = "render")
	private void lobecorp$renderFrame(DeltaTracker deltaTracker, boolean advanceGameTime, Operation<Void> original) {
		PhotonFrameCapture.beginFrame();
		boolean completed = false;
		try {
			original.call(deltaTracker, advanceGameTime);
			completed = true;
		} finally {
			PhotonFrameCapture.endFrame(completed);
		}
	}
}
