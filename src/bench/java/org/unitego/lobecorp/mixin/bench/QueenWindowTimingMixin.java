package org.unitego.lobecorp.mixin.bench;

import org.unitego.seedoflight.client.window.SubWindowManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.window.QueenWindowScenario;

@Mixin(value = SubWindowManager.class, remap = false)
abstract class QueenWindowTimingMixin {
	@Unique private static long lobecorp$windowStart;

	@Inject(method = "render(Lnet/neoforged/neoforge/client/event/RenderFrameEvent$Post;)V", at = @At("HEAD"))
	private static void lobecorp$startWindowFrame(CallbackInfo callback) {
		lobecorp$windowStart = System.nanoTime();
	}

	@Inject(method = "render(Lnet/neoforged/neoforge/client/event/RenderFrameEvent$Post;)V", at = @At("RETURN"))
	private static void lobecorp$finishWindowFrame(CallbackInfo callback) {
		QueenWindowScenario.recordFrame(System.nanoTime() - lobecorp$windowStart);
	}
}
