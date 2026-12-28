package org.unitego.lobecorp.registry.particle;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;

public interface LcParticleTypes {
	DeferredRegister<ParticleType<?>> REGISTER = Lobecorp.register(BuiltInRegistries.PARTICLE_TYPE);

	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_SHORT_SLASH = containment("simple_short_slash");
	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_LONG_SLASH = containment("simple_long_slash");
	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_DOUBLE_SLASH = containment("simple_double_slash");
	DeferredHolder<ParticleType<?>, SimpleParticleType> HORDE_CLEANUP = register("horde_cleanup", false);
	DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD = containment("blood");
	DeferredHolder<ParticleType<?>, SimpleParticleType> SHORT_SMOKE = containment("short_smoke");
	DeferredHolder<ParticleType<?>, SimpleParticleType> QUEEN_REPEL_WAVE = register("queen_repel_wave", true);

	private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name, boolean overrideLimiter) {
		return REGISTER.register(name, () -> new SimpleParticleType(overrideLimiter));
	}

	private static DeferredHolder<ParticleType<?>, SimpleParticleType> containment(String name) {
		return DeferredHolder.create(Registries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("containment", name));
	}

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
		VortexParticleTypes.init(iEventBus);
	}
}
