package org.unitego.lobecorp.registry.world.entity.skill;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.effect.VioletDamageEffects;
import org.unitego.lobecorp.world.entity.skill.ISkillEffect;

import java.util.function.Supplier;

public interface VioletSkillEffects {
	DeferredRegister<ISkillEffect> REGISTER = Lobecorp.register(LcRegistrieKeys.SKILL_EFFECT);
	DeferredHolder<ISkillEffect, ISkillEffect> FRUIT_MELEE = register("fruit_melee", () -> VioletDamageEffects::melee);
	DeferredHolder<ISkillEffect, ISkillEffect> EROSION_DAMAGE = register("violet_erosion_damage", () -> VioletDamageEffects::fixed);

	private static DeferredHolder<ISkillEffect, ISkillEffect> register(String name, Supplier<ISkillEffect> factory) {
		return REGISTER.register(name, factory);
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
