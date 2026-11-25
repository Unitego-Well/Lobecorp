package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponAimSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.LoveAndHateAttack;
import org.unitego.lobecorp.world.entity.skill.weapon.SolemnLamentSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.MagicBulletSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponAttackSkill;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface EgoWeaponSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SODA_ATTACK = registerAttack("soda_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SODA_AIM = registerAim("soda_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PENITENCE_ATTACK = registerAttack("penitence_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PENITENCE_AIM = registerAim("penitence_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DETONATING_BATON_ATTACK = registerAttack("detonating_baton_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DETONATING_BATON_AIM = registerAim("detonating_baton_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> WINGBEAT_ATTACK = registerAttack("wingbeat_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> WINGBEAT_AIM = registerAim("wingbeat_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COMPREHENSION_TETH_ATTACK = registerAttack("comprehension_teth_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COMPREHENSION_TETH_AIM = registerAim("comprehension_teth_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COMPREHENSION_HE_ATTACK = registerAttack("comprehension_he_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COMPREHENSION_HE_AIM = registerAim("comprehension_he_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FOURTH_MATCH_FLAME_ATTACK = registerAttack("fourth_match_flame_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FOURTH_MATCH_FLAME_AIM = registerAim("fourth_match_flame_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLITUDE_ATTACK = registerAttack("solitude_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLITUDE_AIM = registerAim("solitude_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BEAK_ATTACK = registerAttack("beak_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BEAK_AIM = registerAim("beak_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TODAY_IS_EXPRESSION_ATTACK = registerAttack("today_is_expression_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TODAY_IS_EXPRESSION_AIM = registerAim("today_is_expression_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TOUGH_ATTACK = registerAttack("tough_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TOUGH_AIM = registerAim("tough_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ENGULFING_DREAM_ATTACK = registerAttack("engulfing_dream_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ENGULFING_DREAM_AIM = registerAim("engulfing_dream_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CHERRY_BLOSSOMS_ATTACK = registerAttack("cherry_blossoms_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CHERRY_BLOSSOMS_AIM = registerAim("cherry_blossoms_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> RED_EYES_ATTACK = registerAttack("red_eyes_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> RED_EYES_AIM = registerAim("red_eyes_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> RED_EYES_TACHI_ATTACK = registerAttack("red_eyes_tachi_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> RED_EYES_TACHI_AIM = registerAim("red_eyes_tachi_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HORN_ATTACK = registerAttack("horn_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HORN_AIM = registerAim("horn_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> WRIST_CUTTER_ATTACK = registerAttack("wrist_cutter_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> WRIST_CUTTER_AIM = registerAim("wrist_cutter_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> REGRET_ATTACK = registerAttack("regret_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> REGRET_AIM = registerAim("regret_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FRAGMENTS_FROM_SOMEWHERE_ATTACK = registerAttack("fragments_from_somewhere_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FRAGMENTS_FROM_SOMEWHERE_AIM = registerAim("fragments_from_somewhere_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LANTERN_ATTACK = registerAttack("lantern_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LANTERN_AIM = registerAim("lantern_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SO_CUTE_ATTACK = registerAttack("so_cute_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SO_CUTE_AIM = registerAim("so_cute_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> STANDARD_TRAINING_EGO_ATTACK = registerAttack("standard_training_ego_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> STANDARD_TRAINING_EGO_AIM = registerAim("standard_training_ego_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SCREAMING_WEDGE_ATTACK = registerAttack("screaming_wedge_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SCREAMING_WEDGE_AIM = registerAim("screaming_wedge_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HARMONY_ATTACK = registerAttack("harmony_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HARMONY_AIM = registerAim("harmony_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LAETITIA_ATTACK = registerAttack("laetitia_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LAETITIA_AIM = registerAim("laetitia_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SYRINX_ATTACK = registerAttack("syrinx_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SYRINX_AIM = registerAim("syrinx_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GRINDER_MK4_ATTACK = registerAttack("grinder_mk4_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GRINDER_MK4_AIM = registerAim("grinder_mk4_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> OUR_GALAXY_ATTACK = registerAttack("our_galaxy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> OUR_GALAXY_AIM = registerAim("our_galaxy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL_ATTACK = registerAttack("life_for_a_daredevil_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL_AIM = registerAim("life_for_a_daredevil_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GAZE_ATTACK = registerAttack("gaze_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GAZE_AIM = registerAim("gaze_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PLEASURE_ATTACK = registerAttack("pleasure_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PLEASURE_AIM = registerAim("pleasure_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BEAR_PAWS_ATTACK = registerAttack("bear_paws_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BEAR_PAWS_AIM = registerAim("bear_paws_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SANGUINE_DESIRE_ATTACK = registerAttack("sanguine_desire_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SANGUINE_DESIRE_AIM = registerAim("sanguine_desire_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LOGGING_ATTACK = registerAttack("logging_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LOGGING_AIM = registerAim("logging_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FROST_SPLINTER_ATTACK = registerAttack("frost_splinter_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FROST_SPLINTER_AIM = registerAim("frost_splinter_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CHRISTMAS_ATTACK = registerAttack("christmas_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CHRISTMAS_AIM = registerAim("christmas_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HARVEST_ATTACK = registerAttack("harvest_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HARVEST_AIM = registerAim("harvest_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HORNET_ATTACK = registerAttack("hornet_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HORNET_AIM = registerAim("hornet_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FAINT_AROMA_ATTACK = registerAttack("faint_aroma_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FAINT_AROMA_AIM = registerAim("faint_aroma_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> EXUVIAE_ATTACK = registerAttack("exuviae_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> EXUVIAE_AIM = registerAim("exuviae_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HYPOCRISY_ATTACK = registerAttack("hypocrisy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HYPOCRISY_AIM = registerAim("hypocrisy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> IN_THE_NAME_OF_LOVE_AND_HATE_ATTACK = registerLoveAndHate(
			"equipment/in_the_name_of_love_and_hate_weapon/attack", "Staff Combo", "杖击连段",
			TranslationRegistry.register("tooltip.lobecorp.item.skill.normal_attack",
					"Attack with this weapon.", "使用这把武器发动普通攻击。"), LoveAndHateAttack.Combo::new, 0);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> IN_THE_NAME_OF_LOVE_AND_HATE_SPECIAL = registerLoveAndHate(
			"equipment/in_the_name_of_love_and_hate_weapon/special", "Love and Hate", "爱与恨",
			TranslationRegistry.register("tooltip.lobecorp.item.skill.special",
					"Use this weapon's special action.", "施放这把武器的特殊技能。"), LoveAndHateAttack.Special::new, 10 * 20);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> IN_THE_NAME_OF_LOVE_AND_HATE_AIM = registerAim("in_the_name_of_love_and_hate_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CRIMSON_SCAR_ATTACK = registerAttack("crimson_scar_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CRIMSON_SCAR_AIM = registerAim("crimson_scar_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COBALT_SCAR_ATTACK = registerAttack("cobalt_scar_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> COBALT_SCAR_AIM = registerAim("cobalt_scar_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLEMN_LAMENT_BLACK_ATTACK = registerAttack("solemn_lament_black_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLEMN_LAMENT_BLACK_AIM = registerSolemnAim("solemn_lament_black_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLEMN_LAMENT_WHITE_ATTACK = registerAttack("solemn_lament_white_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOLEMN_LAMENT_WHITE_AIM = registerSolemnAim("solemn_lament_white_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MAGIC_BULLET_ATTACK = registerAttack("magic_bullet_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MAGIC_BULLET_AIM = registerAim("magic_bullet_weapon", MagicBulletSkill::new);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BLACK_SWAN_ATTACK = registerAttack("black_swan_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> BLACK_SWAN_AIM = registerAim("black_swan_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ECSTASY_ATTACK = registerAttack("ecstasy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ECSTASY_AIM = registerAim("ecstasy_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> THE_SWORD_SHARPENED_WITH_TEARS_ATTACK = registerAttack("the_sword_sharpened_with_tears_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> THE_SWORD_SHARPENED_WITH_TEARS_AIM = registerAim("the_sword_sharpened_with_tears_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FEATHER_OF_HONOR_ATTACK = registerAttack("feather_of_honor_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> FEATHER_OF_HONOR_AIM = registerAim("feather_of_honor_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DISCORD_ATTACK = registerAttack("discord_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DISCORD_AIM = registerAim("discord_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MOONLIGHT_ATTACK = registerAttack("moonlight_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MOONLIGHT_AIM = registerAim("moonlight_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> AMITA_ATTACK = registerAttack("amita_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> AMITA_AIM = registerAim("amita_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LAMP_ATTACK = registerAttack("lamp_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LAMP_AIM = registerAim("lamp_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GREEN_STEM_ATTACK = registerAttack("green_stem_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GREEN_STEM_AIM = registerAim("green_stem_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SPORE_ATTACK = registerAttack("spore_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SPORE_AIM = registerAim("spore_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HEAVEN_ATTACK = registerAttack("heaven_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> HEAVEN_AIM = registerAim("heaven_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DIFFRACTION_ATTACK = registerAttack("diffraction_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> DIFFRACTION_AIM = registerAim("diffraction_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MIMICRY_ATTACK = registerAttack("mimicry_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> MIMICRY_AIM = registerAim("mimicry_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> JUSTITIA_ATTACK = registerAttack("justitia_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> JUSTITIA_AIM = registerAim("justitia_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PARADISE_LOST_ATTACK = registerAttack("paradise_lost_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PARADISE_LOST_AIM = registerAim("paradise_lost_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TWILIGHT_ATTACK = registerAttack("twilight_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> TWILIGHT_AIM = registerAim("twilight_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GOLD_RUSH_ATTACK = registerAttack("gold_rush_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GOLD_RUSH_AIM = registerAim("gold_rush_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SMILE_ATTACK = registerAttack("smile_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SMILE_AIM = registerAim("smile_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CENSORED_ATTACK = registerAttack("censored_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> CENSORED_AIM = registerAim("censored_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOUND_OF_A_STAR_ATTACK = registerAttack("sound_of_a_star_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SOUND_OF_A_STAR_AIM = registerAim("sound_of_a_star_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PINK_ATTACK = registerAttack("pink_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> PINK_AIM = registerAim("pink_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ADORATION_ATTACK = registerAttack("adoration_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ADORATION_AIM = registerAim("adoration_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SUSPENDED_BELL_ATTACK = registerAttack("suspended_bell_weapon");
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> SUSPENDED_BELL_AIM = registerAim("suspended_bell_weapon");

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> registerLoveAndHate(
			String name, String english, String chinese, String descriptionKey,
			Function<EntitySkill.Properties, ? extends EntitySkill<Player>> factory,
			int cooldownTicks) {
		var holder = register(name, descriptionKey, factory, properties -> properties.group(LcEntitySkillGroups.CURRENT)
				.durationTicks(-1).cooldownTicks(cooldownTicks));
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), english, chinese);
		return holder;
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> registerAttack(String name) {
		return register("equipment/" + name + "/attack",
				TranslationRegistry.register("tooltip.lobecorp.item.skill.normal_attack",
						"Attack with this weapon.", "使用这把武器发动普通攻击。"), WeaponAttackSkill::new, properties -> properties
				.group(LcEntitySkillGroups.WEAPON)
				.allowsConcurrentInstances()
				.effects(new SkillEffectEntry("started", SkillEffects.WEAPON, 1),
						new SkillEffectEntry("activate", SkillEffects.WEAPON, 1),
						new SkillEffectEntry("ended", SkillEffects.WEAPON, 1),
						new SkillEffectEntry("cancelled", SkillEffects.WEAPON, 1)));
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> registerAim(String name) {
		return registerAim(name, WeaponAimSkill::new);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> registerSolemnAim(String name) {
		return registerAim(name, SolemnLamentSkill::new);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> registerAim(
			String name, Function<EntitySkill.Properties, ? extends EntitySkill<Player>> factory) {
		return register("equipment/" + name + "/aim",
				TranslationRegistry.register("tooltip.lobecorp.item.skill.aim", "Enter the aiming stance.", "进入瞄准姿态。"),
				factory, properties -> properties.group(LcEntitySkillGroups.PASSIVE).durationTicks(-1));
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> register(
			String name, String descriptionKey, Function<EntitySkill.Properties, ? extends EntitySkill<Player>> factory,
			UnaryOperator<EntitySkill.Properties> properties) {
		return REGISTER.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties().description(descriptionKey)).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
	}
}
