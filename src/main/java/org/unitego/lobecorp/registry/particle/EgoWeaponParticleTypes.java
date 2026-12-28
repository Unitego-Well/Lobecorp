package org.unitego.lobecorp.registry.particle;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface EgoWeaponParticleTypes {

	DeferredHolder<ParticleType<?>, SimpleParticleType> SOLEMN_LAMENT_BUTTERFLY_BLACK =
			register("solemn_lament_butterfly_black");
	DeferredHolder<ParticleType<?>, SimpleParticleType> SOLEMN_LAMENT_BUTTERFLY_WHITE =
			register("solemn_lament_butterfly_white");

	static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String id) {
		return DeferredHolder.create(Registries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("ego_equipment", id));
	}
}
