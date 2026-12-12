package org.unitego.lobecorp.mixin.photon.runtime.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.photon.client.gameobject.emitter.data.UVAnimationSetting;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.particle.IParticle;
import com.lowdragmc.photon.client.gameobject.particle.TileParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.util.photon.runtime.PhotonLifetimeCycleUtil;

@Mixin(UVAnimationSetting.class)
public abstract class UVAnimationRuntimeMixin {
	@WrapOperation(method = "evaluateInto", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/gameobject/particle/IParticle;getT(F)F"))
	private static float lobecorp$sampleUV(IParticle particle, float partialTicks, Operation<Float> original) {
		float time = original.call(particle, partialTicks);
		if (!(particle instanceof TileParticle tile) || !(tile.getEmitter() instanceof ParticleEmitter emitter)) {
			return time;
		}

		return PhotonLifetimeCycleUtil.sampleUV(time, tile, partialTicks, tile.getConfig().uvAnimation,
				emitter.runtime().uvAnimation.isEnable());
	}
}
