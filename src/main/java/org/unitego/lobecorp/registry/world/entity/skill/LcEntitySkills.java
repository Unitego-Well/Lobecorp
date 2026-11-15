package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface LcEntitySkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);

	static void init(IEventBus iEventBus) {
		SkillEffects.init(iEventBus);
		LcEntitySkillGroups.init(iEventBus);
		SweeperSkills.init();
		TheQueenOfHatredSkills.init();
		EntitySkillDefaults.init();
		EgoEquipmentSkills.init();
		SuspendedBellSkills.init();
		REGISTER.register(iEventBus);
	}

	static <T extends LivingEntity> DeferredHolder<IEntitySkill<?>, ConfiguredSkill<T>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<T>> factory, UnaryOperator<EntitySkill.Properties> properties
	) {
		return register(REGISTER, name, enUs, zhCn, factory, properties);
	}

	static <T extends LivingEntity> DeferredHolder<IEntitySkill<?>, ConfiguredSkill<T>> register(
			DeferredRegister<IEntitySkill<?>> register,
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<T>> factory, UnaryOperator<EntitySkill.Properties> properties
	) {
		DeferredHolder<IEntitySkill<?>, ConfiguredSkill<T>> holder = register.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties()).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
		String key = LangHandler.translationKey("entity_skill", name);
		LangHandler.creates(register.getNamespace(), key, enUs, zhCn);
		return holder;
	}
}
