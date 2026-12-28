package org.unitego.lobecorp.generator;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.data.ParticleDescriptionProvider;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.particle.EgoWeaponParticleTypes;
import org.unitego.lobecorp.registry.particle.LcParticleTypes;
import org.unitego.lobecorp.registry.particle.VortexParticleTypes;

public class ParticleGenerator extends ParticleDescriptionProvider {
	public ParticleGenerator(PackOutput output) {
		super(output);
	}

	@Override
	protected void addDescriptions() {
		spriteSet(LcParticleTypes.SIMPLE_SHORT_SLASH.get(), Identifier.fromNamespaceAndPath("containment", "simple/short_slash"), 6, false);
		spriteSet(LcParticleTypes.SIMPLE_LONG_SLASH.get(), Identifier.fromNamespaceAndPath("containment", "simple/long_slash"), 6, false);
		spriteSet(LcParticleTypes.SIMPLE_DOUBLE_SLASH.get(), Identifier.fromNamespaceAndPath("containment", "simple/double_slash"), 6, false);
		spriteSet(LcParticleTypes.BLOOD.get(), Identifier.fromNamespaceAndPath("containment", "blood"));
		spriteSet(EgoWeaponParticleTypes.SOLEMN_LAMENT_BUTTERFLY_BLACK.get(),
				Identifier.parse("ego_equipment:equipment/solemn_lament/butterfly_black"));
		spriteSet(EgoWeaponParticleTypes.SOLEMN_LAMENT_BUTTERFLY_WHITE.get(),
				Identifier.parse("ego_equipment:equipment/solemn_lament/butterfly_white"));
		spriteSet(LcParticleTypes.SHORT_SMOKE.get(), Identifier.withDefaultNamespace("big_smoke"), 12, false);
		spriteSet(VortexParticleTypes.PURPLE_VORTEX.get(), Lobecorp.id("purple_vortex/frame"), VortexParticleTypes.FRAME_COUNT, false);
		spriteSet(LcParticleTypes.QUEEN_REPEL_WAVE.get(), Identifier.fromNamespaceAndPath("ego_abnormalities", "the_queen_of_hatred/shock_wave"));
	}

	protected void spriteSet(DeferredHolder<ParticleType<?>, ParticleType<?>> type, int numOfTextures, boolean reverse) {
		spriteSet(type.get(), type.getId(), numOfTextures, reverse);
	}

	protected void spriteSet(DeferredHolder<ParticleType<?>, ParticleType<?>> type) {
		spriteSet(type.get(), type.getId());
	}
}
