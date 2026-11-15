package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.equipment.LifeForADaredevilSkill;
import org.unitego.lobecorp.world.entity.skill.equipment.LifeForADaredevilSpecialSkill;
import org.unitego.lobecorp.world.entity.skill.equipment.WeaponAimSkill;
import org.unitego.lobecorp.world.entity.skill.equipment.WeaponAttackSkill;

public interface EgoEquipmentSkills {
	String EQUIPMENT_PREFIX = "equipment/";
	String ATTACK_SUFFIX = "/attack";
	String AIM_SUFFIX = "/aim";

	static String attackPath(String id) {
		return EQUIPMENT_PREFIX + id + ATTACK_SUFFIX;
	}

	static String aimPath(String id) {
		return EQUIPMENT_PREFIX + id + AIM_SUFFIX;
	}
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL = LcEntitySkills.register(
			"equipment/life_for_a_daredevil", "Life for a Daredevil", "决死之心·连击", LifeForADaredevilSkill::new,
			p -> p
					.windupTicks(1)
					.durationTicks(40)
					.recoveryTicks(4)
					.cooldownTicks(0)
					.sequenceCooldown(0)
					.effects(new SkillEffectEntry("contact", Lobecorp.id("weapon"), 1)));

	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> LIFE_FOR_A_DAREDEVIL_SPECIAL = LcEntitySkills.register(
			"equipment/life_for_a_daredevil_special", "Life for a Daredevil Special", "决死之心·特殊攻击",
			LifeForADaredevilSpecialSkill::new,
			p -> p
					.windupTicks(1)
					.durationTicks(38)
					.recoveryTicks(1)
					.cooldownTicks(40)
					.effects(new SkillEffectEntry("contact", Lobecorp.id("weapon"), 1)));

	static void init() {
	}

	static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> weapon(String id) {
		return LcEntitySkills.REGISTER.register(attackPath(id), key -> {
			var settings = new EntitySkill.Properties().id(key)
					.group(LcEntitySkillGroups.WEAPON).allowsConcurrentInstances()
					.effects(new SkillEffectEntry("started", Lobecorp.id("weapon"), 1),
							new SkillEffectEntry("activate", Lobecorp.id("weapon"), 1),
							new SkillEffectEntry("ended", Lobecorp.id("weapon"), 1),
							new SkillEffectEntry("cancelled", Lobecorp.id("weapon"), 1));
			return settings.wrap(new WeaponAttackSkill(settings));
		});
	}

	static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> aim(String id) {
		return LcEntitySkills.REGISTER.register(aimPath(id), key -> {
			var settings = new EntitySkill.Properties().id(key).group(LcEntitySkillGroups.PASSIVE).durationTicks(-1);
			return settings.wrap(new WeaponAimSkill(settings));
		});
	}
}
