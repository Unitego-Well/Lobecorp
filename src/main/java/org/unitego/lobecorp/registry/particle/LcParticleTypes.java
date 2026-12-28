package org.unitego.lobecorp.registry.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;

public interface LcParticleTypes {
	DeferredRegister<ParticleType<?>> REGISTER = Lobecorp.register(BuiltInRegistries.PARTICLE_TYPE);

	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_SHORT_SLASH = register("simple_short_slash", true);
	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_LONG_SLASH = register("simple_long_slash", true);
	DeferredHolder<ParticleType<?>, SimpleParticleType> SIMPLE_DOUBLE_SLASH = register("simple_double_slash", true);
	DeferredHolder<ParticleType<?>, SimpleParticleType> HORDE_CLEANUP = register("horde_cleanup", false);
	DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD = register("blood", true);
	DeferredHolder<ParticleType<?>, SimpleParticleType> SHORT_SMOKE = register("short_smoke", true);
	DeferredHolder<ParticleType<?>, SimpleParticleType> QUEEN_REPEL_WAVE = register("queen_repel_wave", true);

	private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name, boolean overrideLimiter) {
		return REGISTER.register(name, () -> new SimpleParticleType(overrideLimiter));
	}

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
		EgoWeaponParticleTypes.init(iEventBus);
		VortexParticleTypes.init(iEventBus);
	}
}
