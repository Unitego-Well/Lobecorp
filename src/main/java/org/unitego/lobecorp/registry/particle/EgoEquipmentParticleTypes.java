package org.unitego.lobecorp.registry.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;

public interface EgoEquipmentParticleTypes {
	DeferredRegister<ParticleType<?>> REGISTER = Lobecorp.register(BuiltInRegistries.PARTICLE_TYPE);

	DeferredHolder<ParticleType<?>, SimpleParticleType> SOLEMN_LAMENT_BUTTERFLY_BLACK =
			register("solemn_lament_butterfly_black");
	DeferredHolder<ParticleType<?>, SimpleParticleType> SOLEMN_LAMENT_BUTTERFLY_WHITE =
			register("solemn_lament_butterfly_white");

	static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String id) {
		return REGISTER.register(id, () -> new SimpleParticleType(true));
	}

	static void init(IEventBus eventBus) {
		REGISTER.register(eventBus);
	}
}
