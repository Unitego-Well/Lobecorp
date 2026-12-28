package org.unitego.lobecorp.mixin.bench;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.window.QueenWindowScenario;

@Mixin(targets = "org.unitego.seedoflight.client.window.WindowSynchronizer", remap = false)
abstract class QueenWindowLayoutMixin {
	@Inject(method = "snapshot", at = @At("RETURN"), cancellable = true, require = 1)
	private static void lobecorp$benchLayout(CallbackInfoReturnable<Object> result) {
		result.setReturnValue(QueenWindowScenario.benchLayout(result.getReturnValue()));
	}
}
