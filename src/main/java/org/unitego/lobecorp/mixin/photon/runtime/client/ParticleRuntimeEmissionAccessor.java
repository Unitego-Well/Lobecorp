package org.unitego.lobecorp.mixin.photon.runtime.client;

import com.lowdragmc.photon.client.gameobject.emitter.data.EmissionSetting;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/// 为需要独立喷发时序的实例设置原生发射运行态。
@Mixin(ParticleRuntime.class)
public interface ParticleRuntimeEmissionAccessor {
	@Mutable
	@Accessor("emission")
	void lobecorp$setEmission(EmissionSetting.Runtime emission);
}
