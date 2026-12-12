package org.unitego.lobecorp.mixin.bench;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.bench.PhotonRiftSamplingScenario;
import org.unitego.lobecorp.client.photon.playback.WarpAnchorRiftPlayback;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload;

@Mixin(value = WarpAnchorRiftPlayback.class, remap = false)
public abstract class PhotonRiftSamplingMixin {
	@Inject(method = "receive", at = @At("HEAD"))
	private static void rift$begin(Level level, WarpAnchorRiftPayload payload, CallbackInfo callback) {
		PhotonRiftSamplingScenario.observe(level, payload, false);
	}

	@Inject(method = "receive", at = @At("RETURN"))
	private static void rift$end(Level level, WarpAnchorRiftPayload payload, CallbackInfo callback) {
		PhotonRiftSamplingScenario.observe(level, payload, true);
	}
}
