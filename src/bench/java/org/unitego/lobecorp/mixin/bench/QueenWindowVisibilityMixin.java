package org.unitego.lobecorp.mixin.bench;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.window.QueenWindowScenario;

@Mixin(targets = "org.unitego.seedoflight.client.window.NativeSurface", remap = false)
abstract class QueenWindowVisibilityMixin {
	@Unique private static long lobecorp$start;

	@Inject(method = "create(Lorg/unitego/seedoflight/api/client/window/WindowRect;)Lorg/unitego/seedoflight/client/window/NativeSurface;", at = @At("HEAD"))
	private static void lobecorp$beginCreate(CallbackInfoReturnable<Object> callback) {
		lobecorp$start = System.nanoTime();
	}

	@Inject(method = "create(Lorg/unitego/seedoflight/api/client/window/WindowRect;)Lorg/unitego/seedoflight/client/window/NativeSurface;", at = @At("RETURN"))
	private static void lobecorp$endCreate(CallbackInfoReturnable<Object> callback) {
		QueenWindowScenario.recordCost("create", System.nanoTime() - lobecorp$start);
	}

	@Inject(method = {"prepare", "present", "close"}, at = @At("HEAD"))
	private void lobecorp$begin(CallbackInfo callback) {
		lobecorp$start = System.nanoTime();
	}

	@Inject(method = "prepare", at = @At("RETURN"))
	private void lobecorp$endPrepare(CallbackInfo callback) {
		QueenWindowScenario.recordCost("prepare", System.nanoTime() - lobecorp$start);
	}

	@Inject(method = "present", at = @At("RETURN"))
	private void lobecorp$endPresent(CallbackInfo callback) {
		QueenWindowScenario.recordCost("present", System.nanoTime() - lobecorp$start);
	}

	@Inject(method = "close", at = @At("RETURN"))
	private void lobecorp$endClose(CallbackInfo callback) {
		QueenWindowScenario.recordCost("close", System.nanoTime() - lobecorp$start);
	}

	@Inject(method = "show", at = @At("HEAD"), cancellable = true, require = 1)
	private void lobecorp$keepHidden(CallbackInfo callback) {
		callback.cancel();
	}
}
