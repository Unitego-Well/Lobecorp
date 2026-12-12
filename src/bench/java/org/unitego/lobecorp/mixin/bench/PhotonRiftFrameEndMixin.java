package org.unitego.lobecorp.mixin.bench;

import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.bench.PhotonRiftSamplingScenario;
import org.unitego.lobecorp.events.client.ClientRuntimeEvents;

@Mixin(value = ClientRuntimeEvents.class, remap = false)
public abstract class PhotonRiftFrameEndMixin {
	@Inject(method = "onVisualFrameEnd", at = @At("TAIL"))
	private static void rift$frameEnd(RenderFrameEvent.Post event, CallbackInfo callback) {
		PhotonRiftSamplingScenario.frameEnd();
	}
}
