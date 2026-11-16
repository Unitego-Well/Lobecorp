package org.unitego.lobecorp.registry.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;

public interface VortexParticleTypes {
	int FRAME_COUNT = 25;
	DeferredRegister<ParticleType<?>> REGISTER = Lobecorp.register(BuiltInRegistries.PARTICLE_TYPE);
	DeferredHolder<ParticleType<?>, SimpleParticleType> PURPLE_VORTEX = register("purple_vortex");

	@SuppressWarnings("SameParameterValue")
	private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name) {
		return REGISTER.register(name, () -> new SimpleParticleType(true));
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
