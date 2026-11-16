package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.equipment.LifeForADaredevilSkill;
import org.unitego.lobecorp.world.entity.skill.equipment.LifeForADaredevilSpecialSkill;

public interface EgoEquipmentSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL = register(
			"equipment/life_for_a_daredevil", "Life for a Daredevil", "决死之心·连击", LifeForADaredevilSkill::new,
			p -> p
					.windupTicks(1)
					.durationTicks(40)
					.recoveryTicks(4)
					.cooldownTicks(0)
					.sequenceCooldown(0)
					.effects(new SkillEffectEntry("contact", SkillEffects.WEAPON, 1)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL_SPECIAL = register(
			"equipment/life_for_a_daredevil_special", "Life for a Daredevil Special", "决死之心·特殊攻击",
			LifeForADaredevilSpecialSkill::new,
			p -> p
					.windupTicks(1)
					.durationTicks(38)
					.recoveryTicks(1)
					.cooldownTicks(40)
					.effects(new SkillEffectEntry("contact", SkillEffects.WEAPON, 1)));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<Player>> factory,
			UnaryOperator<EntitySkill.Properties> properties) {
		var holder = REGISTER.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties()).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), enUs, zhCn);
		return holder;
	}
}
