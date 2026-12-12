package org.unitego.lobecorp.mixin.bench;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.window.QueenWindowScenario;
import org.unitego.lobecorp.events.client.ClientRuntimeEvents;

@Mixin(value = ClientRuntimeEvents.class, remap = false)
abstract class QueenWindowTimingMixin {
	@Unique private static long lobecorp$windowStart;

	@Inject(method = "onVisualFrameEnd", at = @At(value = "INVOKE",
			target = "Lorg/unitego/lobecorp/client/entity/abnormalitie/the_queen_of_hatred/QueenCalloutPlayback;syncWindows()V"))
	private static void lobecorp$startWindowFrame(CallbackInfo callback) {
		lobecorp$windowStart = System.nanoTime();
	}

	@Inject(method = "onVisualFrameEnd", at = @At("TAIL"))
	private static void lobecorp$finishWindowFrame(CallbackInfo callback) {
		QueenWindowScenario.recordFrame(System.nanoTime() - lobecorp$windowStart);
	}
}
