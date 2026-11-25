package org.unitego.lobecorp.registry.world.entity.skill;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitAttackSkill;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitBulletSkill;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitSelfDestructSkill;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface VioletOrdealSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	SkillEffectEntry SELF_DESTRUCT_HIT = new SkillEffectEntry("contact", VioletSkillEffects.EROSION_DAMAGE, 30);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<FruitOfUnderstanding>> FRUIT_ATTACK = register(
			"fruit_attack", "Normal Attack", "普通攻击", FruitAttackSkill::new,
			properties -> properties
					.windupTicks(15)
					.durationTicks(1)
					.recoveryTicks(19)
					.cooldownTicks(35)
					.effects(new SkillEffectEntry("contact", VioletSkillEffects.FRUIT_MELEE, 1)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<FruitOfUnderstanding>> FRUIT_BULLETS = register(
			"fruit_bullets", "Fruit Barrage", "果实弹幕", FruitBulletSkill::new,
			properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(40)
					.durationTicks(1)
					.cooldownTicks(100));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<FruitOfUnderstanding>> FRUIT_SELF_DESTRUCT = register(
			"fruit_self_destruct", "Self Destruction", "自爆", FruitSelfDestructSkill::new,
			properties -> properties
					.locksNavigation()
					.locksMovement()
					.cannotBeOverridden()
					.windupTicks(100)
					.durationTicks(2)
					.effects(SELF_DESTRUCT_HIT));

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<FruitOfUnderstanding>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<FruitOfUnderstanding>> factory,
			UnaryOperator<EntitySkill.Properties> settings) {
		var holder = REGISTER.register(name, id -> {
			var properties = settings.apply(new EntitySkill.Properties()).id(id);
			return properties.wrap(factory.apply(properties));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), enUs, zhCn);
		return holder;
	}

	static void init(IEventBus bus) {
		VioletSkillEffects.init(bus);
		REGISTER.register(bus);
	}
}
