package org.unitego.lobecorp.mixin.minecraft.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.GameRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.photon.performance.PhotonFrameCapture;
import org.unitego.lobecorp.client.visual.camera.CameraControl;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Shadow
	@Final
	private GameRenderState gameRenderState;

	@Unique
	private boolean lobecorp$hideGameplay;

	@Inject(method = "extractOptions", at = @At("TAIL"))
	private void lobecorp$extractCameraVisibility(CallbackInfo callback) {
		lobecorp$hideGameplay = CameraControl.hidesGameplay();
		gameRenderState.optionsRenderState.hideGui |= lobecorp$hideGameplay;
	}

	@WrapWithCondition(method = "renderLevel", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderScreenEffect(ZZFLnet/minecraft/client/renderer/SubmitNodeCollector;Z)V"))
	private boolean lobecorp$showPlayerScreenEffects(ScreenEffectRenderer renderer, boolean firstPerson, boolean sleeping,
	                                                float partialTick, SubmitNodeCollector collector, boolean hideGui) {
		return !lobecorp$hideGameplay;
	}

	@WrapWithCondition(method = "extractGui", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Gui;extractDebugOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private boolean lobecorp$showDebugHud(Gui gui, GuiGraphicsExtractor graphics) {
		return !lobecorp$hideGameplay;
	}

	@Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
	private void lobecorp$hideBlockOutline(CallbackInfoReturnable<Boolean> callback) {
		if (lobecorp$hideGameplay) {
			callback.setReturnValue(false);
		}
	}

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
