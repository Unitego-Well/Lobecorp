package org.unitego.lobecorp.mixin.photon.runtime.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.photon.client.gameobject.emitter.data.RibbonTrailManager;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.particle.IParticle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.photon.playback.PhotonEmissionAccess;

import java.util.Map;
import java.util.Queue;

@Mixin(ParticleEmitter.class)
public abstract class PhotonParticleEmissionMixin implements PhotonEmissionAccess {
	@Shadow
	@Final
	private Queue<Runnable> pendingSubEmitterSpawns;
	@Unique
	private boolean lobecorp$stopped;
	@Unique
	private boolean lobecorp$preserve;

	@Override
	public boolean lobecorp$emissionStopped() {
		return lobecorp$stopped;
	}

	@Override
	public void lobecorp$emissionStopped(boolean stopped) {
		lobecorp$stopped = stopped;
	}

	@Override
	public void lobecorp$preserveParticles(boolean preserve) {
		lobecorp$preserve = preserve;
	}

	@Override
	public void lobecorp$clearParticles() {
		var emitter = (ParticleEmitter) (Object) this;
		emitter.getParticles().clear();
		emitter.waitToAdded.clear();
		pendingSubEmitterSpawns.clear();
	}

	@ModifyReturnValue(method = "isEmitting()Z", at = @At("RETURN"))
	private boolean lobecorp$keepDraining(boolean original) {
		return original && (!lobecorp$stopped || ((ParticleEmitter) (Object) this).getParticleAmount() != 0);
	}

	@WrapOperation(method = "reset()V", at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V"))
	private void lobecorp$preserveParticles(Map<?, ?> particles, Operation<Void> original) {
		if (!lobecorp$preserve) {
			original.call(particles);
		}
	}

	@WrapOperation(method = "reset()V", at = @At(value = "INVOKE", target = "Ljava/util/Queue;clear()V"))
	private void lobecorp$preservePending(Queue<?> pending, Operation<Void> original) {
		if (!lobecorp$preserve) {
			original.call(pending);
		}
	}

	@WrapOperation(method = "reset()V", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/gameobject/emitter/data/RibbonTrailManager;clear()V"))
	private void lobecorp$preserveRibbons(RibbonTrailManager ribbons, Operation<Void> original) {
		if (!lobecorp$preserve) {
			original.call(ribbons);
		}
	}

	@WrapOperation(method = "reset()V", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/gameobject/emitter/particle/ParticleEmitter;releaseSpawnedRuntimes(Z)V"))
	private void lobecorp$preserveSpawnedRuntimes(ParticleEmitter emitter, boolean force, Operation<Void> original) {
		if (!lobecorp$preserve) {
			original.call(emitter, force);
		}
	}

	@WrapOperation(method = "emitParticle(F)V", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/gameobject/emitter/particle/ParticleEmitter;stepParticles(FZ)V"))
	private void lobecorp$stepParticles(ParticleEmitter emitter, float dt, boolean allowAuthoredEmission,
	                                    Operation<Void> original) {
		original.call(emitter, dt, allowAuthoredEmission && !lobecorp$stopped);
	}

	@Inject(method = "emitParticle(Lcom/lowdragmc/photon/client/gameobject/particle/IParticle;)V", at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockNewParticle(IParticle particle, CallbackInfo ci) {
		if (lobecorp$stopped) {
			ci.cancel();
		}
	}

	@Inject(method = "reset", at = @At("RETURN"))
	private void lobecorp$resetStopped(CallbackInfo ci) {
		lobecorp$stopped = false;
	}
}
