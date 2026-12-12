package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.item.Item;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.UseEffects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.MagicBulletEffect;
import org.unitego.lobecorp.world.entity.skill.weapon.SolemnLamentSkill;
import org.unitego.lobecorp.registry.animation.EgoWeaponHeldAnimations;
import org.unitego.lobecorp.registry.particle.EgoWeaponParticleTypes;
import org.unitego.lobecorp.registry.sound.EgoWeaponSoundEvents;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentMigrationTranslationKeys;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.registry.world.entity.skill.DaredevilWeaponSkills;
import org.unitego.lobecorp.world.item.equipment.weapon.DaredevilWeaponItem;
import org.unitego.lobecorp.registry.world.entity.skill.EgoWeaponSkills;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.component.VirtueRequirements.Scale;
import org.unitego.lobecorp.world.item.component.VirtueRequirements.Target;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.component.weapon.*;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.lobecorp.registry.world.entity.skill.MimicryWeaponSkills;
import org.unitego.lobecorp.world.item.component.weapon.MimicryOperations;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoCrossbowItem;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.equipment.weapon.ParadiseLostItem;

import java.util.List;
import java.util.function.BiFunction;

public interface EgoWeaponItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	int TWILIGHT_REQUIRED_VIRTUE_POINTS = 111;

	DeferredItem<EgoWeaponItem> SODA = register("Soda", "美味苏打", new EgoWeaponItem.Builder("soda_weapon", EgoWeaponSkills.SODA_ATTACK, EgoWeaponSkills.SODA_AIM)
			.description(TranslationRegistry.register("item.lobecorp.soda_weapon.description",
					"The purple pistol gives off a scent of grapes with every shot.",
					"紫色手枪开火时散出葡萄气味。"))
			.level(DangerLevel.ZAYIN)
			.damage(0.667F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> PENITENCE = register("Penitence", "忏悔", new EgoWeaponItem.Builder("penitence_weapon", EgoWeaponSkills.PENITENCE_ATTACK, EgoWeaponSkills.PENITENCE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.penitence_weapon.description",
					"Crowned with thorns, the skull gazes upon sin and offers a little comfort to the just.",
					"荆冠骷髅凝视罪过，给心怀正义者一丝安慰。"))
			.level(DangerLevel.ZAYIN)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> DETONATING_BATON = register("Detonating Baton", "镇暴棍", new EgoWeaponItem.Builder("detonating_baton_weapon", EgoWeaponSkills.DETONATING_BATON_ATTACK, EgoWeaponSkills.DETONATING_BATON_AIM)
			.level(DangerLevel.ZAYIN)
			.damage(1.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> WINGBEAT = register("Wingbeat", "翅振", new EgoWeaponItem.Builder("wingbeat_weapon", EgoWeaponSkills.WINGBEAT_ATTACK, EgoWeaponSkills.WINGBEAT_AIM)
			.description(TranslationRegistry.register("item.lobecorp.wingbeat_weapon.description",
					"A fairy's blessing glimmers on the little weapon. It weighs far more than it looks.",
					"妖精的祝福化为微光，小巧武器却格外沉重。"))
			.level(DangerLevel.ZAYIN)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> COMPREHENSION_TETH = register("Comprehension Teth", "理解", new EgoWeaponItem.Builder("comprehension_teth_weapon", EgoWeaponSkills.COMPREHENSION_TETH_ATTACK, EgoWeaponSkills.COMPREHENSION_TETH_AIM)
			.level(DangerLevel.TETH)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new ToolActionComponent(ToolActionComponent.Kind.SWORD, 2))
			.pending(EgoEquipmentTranslationKeys.PENDING_COMPREHENSION_TETH));

	DeferredItem<EgoWeaponItem> COMPREHENSION_HE = register("Comprehension He", "理解", new EgoWeaponItem.Builder("comprehension_he_weapon", EgoWeaponSkills.COMPREHENSION_HE_ATTACK, EgoWeaponSkills.COMPREHENSION_HE_AIM)
			.level(DangerLevel.HE)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new ToolActionComponent(ToolActionComponent.Kind.SWORD, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_COMPREHENSION_HE));

	DeferredItem<EgoWeaponItem> FOURTH_MATCH_FLAME = register("Fourth Match Flame", "终末火柴之光", new EgoWeaponItem.Builder("fourth_match_flame_weapon", EgoWeaponSkills.FOURTH_MATCH_FLAME_ATTACK, EgoWeaponSkills.FOURTH_MATCH_FLAME_AIM)
			.description(TranslationRegistry.register("item.lobecorp.fourth_match_flame_weapon.description",
					"The match burns away the last of its warmth. Those it wounds lose consciousness in a haze of hatred.",
					"火柴燃尽温暖，伤者在恨意中失去意识。"))
			.level(DangerLevel.TETH)
			.damage(25.0F)
			.speed(5.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SOLITUDE = register("Solitude", "孤独", new EgoWeaponItem.Builder("solitude_weapon", EgoWeaponSkills.SOLITUDE_ATTACK, EgoWeaponSkills.SOLITUDE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.solitude_weapon.description",
					"The loneliness fired from this rusty gun leaves a hollow in the soul.",
					"锈枪射出的孤独在灵魂里留下空洞。"))
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> BEAK = register("Beak", "小喙", new EgoWeaponItem.Builder("beak_weapon", EgoWeaponSkills.BEAK_ATTACK, EgoWeaponSkills.BEAK_AIM)
			.description(TranslationRegistry.register("item.lobecorp.beak_weapon.description",
					"The little gun fires spiked rounds that make its wounds hurt all the more.",
					"小枪的刺状弹丸会加剧伤痛。"))
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> TODAY_IS_EXPRESSION = register("Today Is Expression", "此刻的神色", new EgoWeaponItem.Builder("today_is_expression_weapon", EgoWeaponSkills.TODAY_IS_EXPRESSION_ATTACK, EgoWeaponSkills.TODAY_IS_EXPRESSION_AIM)
			.description(TranslationRegistry.register("item.lobecorp.today_is_expression_weapon.description",
					"Different expressions are sewn onto the weapon like patches.",
					"多种表情如补丁缝在武器上。"))
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> TOUGH = register("Tough", "谢顶之灾", new EgoWeaponItem.Builder("tough_weapon", EgoWeaponSkills.TOUGH_ATTACK, EgoWeaponSkills.TOUGH_AIM)
			.description(TranslationRegistry.register("item.lobecorp.tough_weapon.description",
					"The sidearm recalls a detective who lets only the bald follow in his footsteps.",
					"配枪使人联想到一名只许光头效仿的警探。"))
			.level(DangerLevel.TETH)
			.damage(3.0F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_TOUGH));

	DeferredItem<EgoWeaponItem> ENGULFING_DREAM = register("Engulfing Dream", "迷魂梦境", new EgoWeaponItem.Builder("engulfing_dream_weapon", EgoWeaponSkills.ENGULFING_DREAM_ATTACK, EgoWeaponSkills.ENGULFING_DREAM_AIM)
			.description(TranslationRegistry.register("item.lobecorp.engulfing_dream_weapon.description",
					"This weapon is meant to wake those lost in pleasant dreams.",
					"武器意在唤醒沉迷美梦的人。"))
			.level(DangerLevel.TETH)
			.damage(1.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(8.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> CHERRY_BLOSSOMS = register("Cherry Blossoms", "落樱", new EgoWeaponItem.Builder("cherry_blossoms_weapon", EgoWeaponSkills.CHERRY_BLOSSOMS_ATTACK, EgoWeaponSkills.CHERRY_BLOSSOMS_AIM)
			.description(TranslationRegistry.register("item.lobecorp.cherry_blossoms_weapon.description",
					"The fan's shadow scatters into falling petals. The spring wind is still cold. It is too early for blossoms.",
					"扇影散作落花，春风仍寒，花期尚未到来。"))
			.level(DangerLevel.TETH)
			.damage(1.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(5.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> RED_EYES = register("Red Eyes", "赤瞳", new EgoWeaponItem.Builder("red_eyes_weapon", EgoWeaponSkills.RED_EYES_ATTACK, EgoWeaponSkills.RED_EYES_AIM)
			.description(TranslationRegistry.register("item.lobecorp.red_eyes_weapon.description",
					"Red light reveals hidden prey. Look into the spider's eyes and it may take control of you.",
					"红光照出藏匿的猎物，凝视蛛眼却可能被操控。"))
			.level(DangerLevel.TETH)
			.damage(8.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.RED_EYES_COMBAT_SPEED));

	DeferredItem<EgoWeaponItem> RED_EYES_TACHI = register("Red Eyes Tachi", "赤瞳-太刀", new EgoWeaponItem.Builder("red_eyes_tachi_weapon", EgoWeaponSkills.RED_EYES_TACHI_ATTACK, EgoWeaponSkills.RED_EYES_TACHI_AIM)
			.description(TranslationRegistry.register("item.lobecorp.red_eyes_tachi_weapon.description",
					"Red light reveals hidden prey. Look into the spider's eyes and it may take control of you.",
					"红光照出藏匿的猎物，凝视蛛眼却可能被操控。"))
			.level(DangerLevel.TETH)
			.damage(8.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new ToolActionComponent(ToolActionComponent.Kind.SWORD, 2))
			.component(new HuntingComponent(10, 100))
			.pending(EgoEquipmentTranslationKeys.PENDING_RED_EYES_TACHI)
			.pending(EquipmentMigrationTranslationKeys.HUNTING_DISPLAY));

	DeferredItem<EgoWeaponItem> HORN = register("Horn", "犄角", new EgoWeaponItem.Builder("horn_weapon", EgoWeaponSkills.HORN_ATTACK, EgoWeaponSkills.HORN_AIM)
			.description(TranslationRegistry.register("item.lobecorp.horn_weapon.description",
					"A flower bud lies hidden in the horn. Only when it pierces a heart does the bud turn blood red.",
					"花苞藏在犄角里，刺入心脏后才见血色。"))
			.level(DangerLevel.TETH)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> WRIST_CUTTER = register("Wrist Cutter", "割腕者", new EgoWeaponItem.Builder("wrist_cutter_weapon", EgoWeaponSkills.WRIST_CUTTER_ATTACK, EgoWeaponSkills.WRIST_CUTTER_AIM)
			.description(TranslationRegistry.register("item.lobecorp.wrist_cutter_weapon.description",
					"The bloodstained blade severs bone. It also marks the end of happiness.",
					"染血之刃截断骨骼，也象征幸福的断绝。"))
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(2.4)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> REGRET = register("Regret", "悔恨", new EgoWeaponItem.Builder("regret_weapon", EgoWeaponSkills.REGRET_ATTACK, EgoWeaponSkills.REGRET_AIM)
			.description(TranslationRegistry.register("item.lobecorp.regret_weapon.description",
					"The remorse of a prisoner subjected to experiments gives weight to the blow.",
					"实验囚徒的悔恨凝作沉重一击。"))
			.level(DangerLevel.TETH)
			.damage(15.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> FRAGMENTS_FROM_SOMEWHERE = register("Fragments From Somewhere", "彼方的裂片", new EgoWeaponItem.Builder("fragments_from_somewhere_weapon", EgoWeaponSkills.FRAGMENTS_FROM_SOMEWHERE_ATTACK, EgoWeaponSkills.FRAGMENTS_FROM_SOMEWHERE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.fragments_from_somewhere_weapon.description",
					"The spear draws the mind into endless depths. It glows when it catches an echo from another world.",
					"长矛把思绪引向无尽深处，遇异界回声会发亮。"))
			.level(DangerLevel.TETH)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.FRAGMENTS_COMBAT_BOUNDARY));

	DeferredItem<EgoWeaponItem> LANTERN = register("Lantern", "诱捕幻灯", new EgoWeaponItem.Builder("lantern_weapon", EgoWeaponSkills.LANTERN_ATTACK, EgoWeaponSkills.LANTERN_AIM)
			.description(TranslationRegistry.register("item.lobecorp.lantern_weapon.description",
					"Its glowing organ can light the way or lure an enemy closer. The exposed fangs make people recoil.",
					"发亮器官可照路或诱敌，外露尖牙令人退避。"))
			.level(DangerLevel.TETH)
			.damage(15.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SO_CUTE = register("So Cute", "超特么可爱！！！", new EgoWeaponItem.Builder("so_cute_weapon", EgoWeaponSkills.SO_CUTE_ATTACK, EgoWeaponSkills.SO_CUTE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.so_cute_weapon.description",
					"Soft paw pads conceal sharp claws. Use them long enough and the beast within may wake.",
					"软肉垫藏着利爪，久用可能唤醒兽性。"))
			.level(DangerLevel.TETH)
			.damage(5.0F)
			.speed(4.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> STANDARD_TRAINING_EGO = register("Standard Training Ego", "教学用E.G.O武器", new EgoWeaponItem.Builder("standard_training_ego_weapon", EgoWeaponSkills.STANDARD_TRAINING_EGO_ATTACK, EgoWeaponSkills.STANDARD_TRAINING_EGO_AIM)
			.description(TranslationRegistry.register("item.lobecorp.standard_training_ego_weapon.description",
					"Issued to new managers for basic training.",
					"供新任主管进行基础训练。"))
			.level(DangerLevel.TETH)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoCrossbowItem> SCREAMING_WEDGE = registerCrossbow("Screaming Wedge", "刺耳嚎叫", new EgoWeaponItem.Builder("screaming_wedge_weapon", EgoWeaponSkills.SCREAMING_WEDGE_ATTACK, EgoWeaponSkills.SCREAMING_WEDGE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.screaming_wedge_weapon.description",
					"The bolts scream through the air. Long strands of tangled hair tug at the wielder.",
					"弩箭破空如尖叫，缠绕长发拽住使用者。"))
			.level(DangerLevel.HE)
			.damage(12.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> HARMONY = register("Harmony", "谐奏放射器", new EgoWeaponItem.Builder("harmony_weapon", EgoWeaponSkills.HARMONY_ATTACK, EgoWeaponSkills.HARMONY_AIM)
			.description(TranslationRegistry.register("item.lobecorp.harmony_weapon.description",
					"The old machine's music is hard to resist. Playing it drains everything from the musician.",
					"破旧机器的乐曲引人沉迷，演奏却耗尽自己。"))
			.level(DangerLevel.HE)
			.damage(40.0F)
			.speed(5.0)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_HARMONY));

	DeferredItem<EgoWeaponItem> LAETITIA = register("Laetitia", "蕾蒂希娅", new EgoWeaponItem.Builder("laetitia_weapon", EgoWeaponSkills.LAETITIA_ATTACK, EgoWeaponSkills.LAETITIA_AIM)
			.description(TranslationRegistry.register("item.lobecorp.laetitia_weapon.description",
					"A child's wish for happiness lingers in the simple ornament.",
					"粗朴饰物留有孩童追求幸福的愿望。"))
			.level(DangerLevel.HE)
			.damage(5.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SYRINX = register("Syrinx", "泣婴", new EgoWeaponItem.Builder("syrinx_weapon", EgoWeaponSkills.SYRINX_ATTACK, EgoWeaponSkills.SYRINX_AIM)
			.description(TranslationRegistry.register("item.lobecorp.syrinx_weapon.description",
					"A primal wail drowns out everything, even thought.",
					"本能的哭号盖过一切，使人无法思考。"))
			.level(DangerLevel.HE)
			.damage(3.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> GRINDER_MK4 = register("Grinder Mk4", "粉碎机Mk4", new EgoWeaponItem.Builder("grinder_mk4_weapon", EgoWeaponSkills.GRINDER_MK4_ATTACK, EgoWeaponSkills.GRINDER_MK4_AIM)
			.description(TranslationRegistry.register("item.lobecorp.grinder_mk4_weapon.description",
					"The saw teeth cut cleanly. Operating it is easy. Controlling the consequences is harder.",
					"锯齿切割干脆，操作简单却难控制后果。"))
			.level(DangerLevel.HE)
			.damage(1.5F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(6))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> OUR_GALAXY = register("Our Galaxy", "小小银河", new EgoWeaponItem.Builder("our_galaxy_weapon", EgoWeaponSkills.OUR_GALAXY_ATTACK, EgoWeaponSkills.OUR_GALAXY_AIM)
			.description(TranslationRegistry.register("item.lobecorp.our_galaxy_weapon.description",
					"The pebble in your palm becomes a night sky. At the sound of weeping, its stars light the void.",
					"掌中石子化为星空，哭声让星辰照亮虚空。"))
			.level(DangerLevel.HE)
			.damage(11.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(8.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> LIFE_FOR_A_DAREDEVIL = register("Life For A Daredevil", "决死之心", new EgoWeaponItem.Builder("life_for_a_daredevil_weapon", EgoWeaponSkills.LIFE_FOR_A_DAREDEVIL_ATTACK, EgoWeaponSkills.LIFE_FOR_A_DAREDEVIL_AIM)
			.description(TranslationRegistry.register("item.lobecorp.life_for_a_daredevil_weapon.description",
					"The old sword inherits the obsession of its original. It is useless in a coward's hand.",
					"古剑承袭原型执念，在怯懦者手中无用。"))
			.level(DangerLevel.HE)
			.damage(8.0F)
			.speed(1.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 2, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new SkillAttackDefinition(4.0, DaredevilWeaponSkills.LIFE_FOR_A_DAREDEVIL,
					DaredevilWeaponSkills.LIFE_FOR_A_DAREDEVIL_SPECIAL))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)), DaredevilWeaponItem::new);

	DeferredItem<EgoWeaponItem> GAZE = register("Gaze", "凝视", new EgoWeaponItem.Builder("gaze_weapon", EgoWeaponSkills.GAZE_ATTACK, EgoWeaponSkills.GAZE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.gaze_weapon.description",
					"An eye behind the keyhole keeps watch on the target, guarding the wielder against ambush.",
					"钥匙孔后的视线盯住目标，使持有者免于伏击。"))
			.level(DangerLevel.HE)
			.damage(3.0F)
			.speed(2.9)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(9))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/gaze"), LcDamageType.PHYSICS, 2, 20, 100))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> PLEASURE = register("Pleasure", "因乐癫狂", new EgoWeaponItem.Builder("pleasure_weapon", EgoWeaponSkills.PLEASURE_ATTACK, EgoWeaponSkills.PLEASURE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.pleasure_weapon.description",
					"The powder from the thorns spreads a pleasure so intense that those who feel it lose themselves.",
					"棘刺粉末传播难以承受的快感，使人迷失。"))
			.level(DangerLevel.HE)
			.damage(2.5F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/pleasure"), LcDamageType.SPIRIT, 2, 20, 100)));

	DeferredItem<EgoWeaponItem> BEAR_PAWS = register("Bear Paws", "熊熊抱", new EgoWeaponItem.Builder("bear_paws_weapon", EgoWeaponSkills.BEAR_PAWS_ATTACK, EgoWeaponSkills.BEAR_PAWS_AIM)
			.description(TranslationRegistry.register("item.lobecorp.bear_paws_weapon.description",
					"Its cute appearance and tufts of loose stuffing conceal startling strength.",
					"可爱外形与露出的棉絮掩着惊人力量。"))
			.level(DangerLevel.HE)
			.damage(7.0F)
			.speed(4.0)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SANGUINE_DESIRE = register("Sanguine Desire", "血之渴望", new EgoWeaponItem.Builder("sanguine_desire_weapon", EgoWeaponSkills.SANGUINE_DESIRE_ATTACK, EgoWeaponSkills.SANGUINE_DESIRE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.sanguine_desire_weapon.description",
					"The light axe favors those of firm conviction. Desire can still make them lose control.",
					"轻斧青睐信念坚定的人，欲望会使人失控。"))
			.level(DangerLevel.HE)
			.damage(6.0F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new ToolActionComponent(ToolActionComponent.Kind.AXE, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_SANGUINE_DESIRE)
			.pending(EquipmentMigrationTranslationKeys.AXE_NEGATIVE_MINING_SPEED));

	DeferredItem<EgoWeaponItem> LOGGING = register("Logging", "伐木者", new EgoWeaponItem.Builder("logging_weapon", EgoWeaponSkills.LOGGING_ATTACK, EgoWeaponSkills.LOGGING_AIM)
			.description(TranslationRegistry.register("item.lobecorp.logging_weapon.description",
					"The polished axe blade cuts through timber and anyone who stands in its way.",
					"磨亮的斧刃可以伐木，也能砍开拦路者。"))
			.level(DangerLevel.HE)
			.damage(17.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> FROST_SPLINTER = register("Frost Splinter", "霜之碎片", new EgoWeaponItem.Builder("frost_splinter_weapon", EgoWeaponSkills.FROST_SPLINTER_ATTACK, EgoWeaponSkills.FROST_SPLINTER_AIM)
			.description(TranslationRegistry.register("item.lobecorp.frost_splinter_weapon.description",
					"The ice lance leaves those it strikes briefly disoriented. In time, warmth will melt it.",
					"冰枪使受击者短暂迷失，遇暖终会消融。"))
			.level(DangerLevel.HE)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new SlowOnHitComponent(60)));

	DeferredItem<EgoWeaponItem> CHRISTMAS = register("Christmas", "悲惨圣诞", new EgoWeaponItem.Builder("christmas_weapon", EgoWeaponSkills.CHRISTMAS_ATTACK, EgoWeaponSkills.CHRISTMAS_AIM)
			.description(TranslationRegistry.register("item.lobecorp.christmas_weapon.description",
					"Colorful hides stitched together recall holidays long past. They hide the source of the weapon's power.",
					"彩皮缝出过去的节日，暗藏着力量来源。"))
			.level(DangerLevel.HE)
			.damage(12.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> HARVEST = register("Harvest", "猎头长耙", new EgoWeaponItem.Builder("harvest_weapon", EgoWeaponSkills.HARVEST_ATTACK, EgoWeaponSkills.HARVEST_AIM)
			.description(TranslationRegistry.register("item.lobecorp.harvest_weapon.description",
					"The wisdom seeker's rake takes the brains of the clever.",
					"求智慧者的耙子夺走聪明人的脑髓。"))
			.level(DangerLevel.HE)
			.damage(8.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> HORNET = register("Hornet", "黄蜂", new EgoWeaponItem.Builder("hornet_weapon", EgoWeaponSkills.HORNET_ATTACK, EgoWeaponSkills.HORNET_AIM)
			.description(TranslationRegistry.register("item.lobecorp.hornet_weapon.description",
					"The bullets fly toward danger as the swarm once did when it gave its life for the kingdom.",
					"子弹飞向威胁，重演蜂群为王国牺牲的历史。"))
			.level(DangerLevel.WAW)
			.damage(7.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoCrossbowItem> FAINT_AROMA = registerCrossbow("Faint Aroma", "余香", new EgoWeaponItem.Builder("faint_aroma_weapon", EgoWeaponSkills.FAINT_AROMA_ATTACK, EgoWeaponSkills.FAINT_AROMA_AIM)
			.description(TranslationRegistry.register("item.lobecorp.faint_aroma_weapon.description",
					"The scent of the forest follows the weapon. Flowers spring up wherever its blunt arrows land.",
					"林间香气跟随武器，钝箭落处生出鲜花。"))
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> EXUVIAE = register("Exuviae", "脱落之皮", new EgoWeaponItem.Builder("exuviae_weapon", EgoWeaponSkills.EXUVIAE_ATTACK, EgoWeaponSkills.EXUVIAE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.exuviae_weapon.description",
					"Its slick feel unsettles some who wield it.",
					"滑腻的触感让一些使用者不安。"))
			.level(DangerLevel.WAW)
			.damage(42.5F)
			.speed(5.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 0, 4))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_EXUVIAE));

	DeferredItem<EgoCrossbowItem> HYPOCRISY = registerCrossbow("Hypocrisy", "伪善", new EgoWeaponItem.Builder("hypocrisy_weapon", EgoWeaponSkills.HYPOCRISY_ATTACK, EgoWeaponSkills.HYPOCRISY_AIM)
			.description(TranslationRegistry.register("item.lobecorp.hypocrisy_weapon.description",
					"Keep the evergreen crossbow away from nature. The tree takes faith as reason enough to grant its blessing.",
					"常青弩应远离自然，树把信念当作赐福的理由。"))
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> IN_THE_NAME_OF_LOVE_AND_HATE = register("In The Name Of Love And Hate", "以爱与恨之名", new EgoWeaponItem.Builder("in_the_name_of_love_and_hate_weapon", EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_ATTACK, EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.in_the_name_of_love_and_hate_weapon.description",
					"The wand consumes the wicked in holy light as love slowly turns to obsession.",
					"魔杖以圣光焚尽恶徒，爱逐渐异化为执念。"))
			.component(EgoWeaponHeldAnimations.LOVE_AND_HATE)
			.level(DangerLevel.WAW)
			.damage(6.5F)
			.speed(0.83)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 3, 4))
			.damageTypes(new WeaponDamageTypes(
					List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL),
					WeaponDamageTypes.Selection.RANDOM))
			.attack(new SkillAttackDefinition(3.0, EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_ATTACK,
					EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_SPECIAL))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> CRIMSON_SCAR = register("Crimson Scar", "猩红创痕", new EgoWeaponItem.Builder("crimson_scar_weapon", EgoWeaponSkills.CRIMSON_SCAR_ATTACK, EgoWeaponSkills.CRIMSON_SCAR_AIM)
			.description(TranslationRegistry.register("item.lobecorp.crimson_scar_weapon.description",
					"Steel and gunpowder go hand in hand. The mercenary's hatred drives home a decisive blow.",
					"钢与火药相伴，佣兵的恨意催出决绝一击。"))
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.53)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 3, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new LowHealthDamageComponent(.5F, false, 1.5F)));

	DeferredItem<EgoWeaponItem> COBALT_SCAR = register("Cobalt Scar", "郁蓝创痕", new EgoWeaponItem.Builder("cobalt_scar_weapon", EgoWeaponSkills.COBALT_SCAR_ATTACK, EgoWeaponSkills.COBALT_SCAR_AIM)
			.description(TranslationRegistry.register("item.lobecorp.cobalt_scar_weapon.description",
					"The claw marks of a vicious wolf leave wounds that keep bleeding.",
					"恶狼般的爪痕让伤口持续流血。"))
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(1.83)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 3, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new LowHealthDamageComponent(.5F, true, 1.5F))
			.pending(EgoEquipmentTranslationKeys.PENDING_COBALT_SCAR));

	DeferredItem<EgoWeaponItem> SOLEMN_LAMENT_BLACK = registerSolemn("Solemn Lament Black", "圣宣-黑", new EgoWeaponItem.Builder("solemn_lament_black_weapon", EgoWeaponSkills.SOLEMN_LAMENT_BLACK_ATTACK, EgoWeaponSkills.SOLEMN_LAMENT_BLACK_AIM)
			.description(TranslationRegistry.register("item.lobecorp.solemn_lament_black_weapon.description",
					"Of the twin pistols, one mourns the dead and the other mourns the living.",
					"双枪分别向死者与仍活着的人致哀。"))
			.component(EgoWeaponHeldAnimations.SOLEMN_LAMENT)
			.level(DangerLevel.WAW)
			.damage(2.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 3, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, SolemnLamentSkill.shot(EgoWeaponParticleTypes.SOLEMN_LAMENT_BUTTERFLY_BLACK::get),
					RangedAttackDefinition.HandPolicy.BOTH, true, EgoWeaponSoundEvents.SOLEMN_BLACK::get))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SOLEMN_LAMENT_WHITE = registerSolemn("Solemn Lament White", "圣宣-白", new EgoWeaponItem.Builder("solemn_lament_white_weapon", EgoWeaponSkills.SOLEMN_LAMENT_WHITE_ATTACK, EgoWeaponSkills.SOLEMN_LAMENT_WHITE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.solemn_lament_white_weapon.description",
					"Of the twin pistols, one mourns the dead and the other mourns the living.",
					"双枪分别向死者与仍活着的人致哀。"))
			.component(EgoWeaponHeldAnimations.SOLEMN_LAMENT)
			.level(DangerLevel.WAW)
			.damage(2.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 3, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, SolemnLamentSkill.shot(EgoWeaponParticleTypes.SOLEMN_LAMENT_BUTTERFLY_WHITE::get),
					RangedAttackDefinition.HandPolicy.BOTH, true, EgoWeaponSoundEvents.SOLEMN_WHITE::get))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> MAGIC_BULLET = register("Magic Bullet", "魔弹", new EgoWeaponItem.Builder("magic_bullet_weapon", EgoWeaponSkills.MAGIC_BULLET_ATTACK, EgoWeaponSkills.MAGIC_BULLET_AIM)
			.description(TranslationRegistry.register("item.lobecorp.magic_bullet_weapon.description",
					"Extracted magic drives the bullets straight down the corridor on a level trajectory.",
					"枪弹依靠提取的魔力水平贯穿走廊。"))
			.component(EgoWeaponHeldAnimations.MAGIC_BULLET)
			.level(DangerLevel.WAW)
			.damage(21.0F)
			.speed(2.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(MagicBulletEffect.RANGE, MagicBulletEffect.SHOT,
					RangedAttackDefinition.HandPolicy.MAIN_HAND, true))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.FRIENDLY_FIRE)));

	DeferredItem<EgoWeaponItem> BLACK_SWAN = register("Black Swan", "黑天鹅", new EgoWeaponItem.Builder("black_swan_weapon", EgoWeaponSkills.BLACK_SWAN_ATTACK, EgoWeaponSkills.BLACK_SWAN_AIM)
			.description(TranslationRegistry.register("item.lobecorp.black_swan_weapon.description",
					"An old parasol is all that remains of a long dream and a nettle shirt meant to break a curse.",
					"解咒的荨麻衣与漫长的梦留下一柄旧阳伞。"))
			.level(DangerLevel.WAW)
			.damage(6.0F)
			.speed(1.63)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(2))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_BLACK_SWAN)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> ECSTASY = register("Ecstasy", "沉醉", new EgoWeaponItem.Builder("ecstasy_weapon", EgoWeaponSkills.ECSTASY_ATTACK, EgoWeaponSkills.ECSTASY_AIM)
			.description(TranslationRegistry.register("item.lobecorp.ecstasy_weapon.description",
					"Bright stripes make the weapon look like a child's colorful toy.",
					"明艳条纹让武器像孩童的彩色玩具。"))
			.level(DangerLevel.WAW)
			.damage(3.0F)
			.speed(0.83)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(10.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> THE_SWORD_SHARPENED_WITH_TEARS = register("The Sword Sharpened With Tears", "盈泪之剑", new EgoWeaponItem.Builder("the_sword_sharpened_with_tears_weapon", EgoWeaponSkills.THE_SWORD_SHARPENED_WITH_TEARS_ATTACK, EgoWeaponSkills.THE_SWORD_SHARPENED_WITH_TEARS_AIM)
			.description(TranslationRegistry.register("item.lobecorp.the_sword_sharpened_with_tears_weapon.description",
					"Even a novice can thrust swiftly with this rapier. Courtesy earned no forgiveness.",
					"细剑让生手也能迅疾突刺，守礼并未带来宽恕。"))
			.level(DangerLevel.WAW)
			.damage(10.5F)
			.speed(1.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 0, 4))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new ChanceAttackComponent(.3F, List.of(
					new DamageRoll(1, 2), new DamageRoll(1, 2), new DamageRoll(1, 2),
					new DamageRoll(1, 2), new DamageRoll(1, 2), new DamageRoll(1, 2),
					new DamageRoll(1, 2), new DamageRoll(1, 2), new DamageRoll(1, 2),
					new DamageRoll(9, 12)), List.of()))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> FEATHER_OF_HONOR = register("Feather Of Honor", "荣耀之羽", new EgoWeaponItem.Builder("feather_of_honor_weapon", EgoWeaponSkills.FEATHER_OF_HONOR_ATTACK, EgoWeaponSkills.FEATHER_OF_HONOR_AIM)
			.description(TranslationRegistry.register("item.lobecorp.feather_of_honor_weapon.description",
					"The flaming feathers thaw frozen hearts. The Firebird hopes people will find their passion again.",
					"羽焰融化心霜，火鸟盼人重拾热情。"))
			.level(DangerLevel.WAW)
			.damage(4.5F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(15.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> DISCORD = register("Discord", "不和", new EgoWeaponItem.Builder("discord_weapon", EgoWeaponSkills.DISCORD_ATTACK, EgoWeaponSkills.DISCORD_AIM)
			.description(TranslationRegistry.register("item.lobecorp.discord_weapon.description",
					"A shadow thrown out of balance wraps the blade as life and death turn in an endless cycle.",
					"刀锋裹着失衡的阴影，生死在轮回中流转。"))
			.level(DangerLevel.WAW)
			.damage(9.0F)
			.speed(1.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new ChanceAttackComponent(.1F, List.of(
					DamageRoll.fixed(2.5F), DamageRoll.fixed(2.5F), DamageRoll.fixed(2.5F), DamageRoll.fixed(2.5F),
					new DamageRoll(9, 12)), List.of()))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> MOONLIGHT = register("Moonlight", "月光", new EgoWeaponItem.Builder("moonlight_weapon", EgoWeaponSkills.MOONLIGHT_ATTACK, EgoWeaponSkills.MOONLIGHT_AIM)
			.description(TranslationRegistry.register("item.lobecorp.moonlight_weapon.description",
					"The serpent-adorned cane remembers the melody the dead longed for. It leaves the listener in a daze.",
					"蛇饰手杖怀念亡者渴求的旋律，令人恍惚。"))
			.level(DangerLevel.WAW)
			.damage(9.0F)
			.speed(1.17)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 0, 4))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new ChanceAttackComponent(.15F,
					List.of(DamageRoll.fixed(5.5F), DamageRoll.fixed(5.5F), DamageRoll.fixed(10)),
					List.of(LcDamageType.EROSION)))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_MOONLIGHT)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> AMITA = register("Amita", "无量", new EgoWeaponItem.Builder("amita_weapon", EgoWeaponSkills.AMITA_ATTACK, EgoWeaponSkills.AMITA_AIM)
			.description(TranslationRegistry.register("item.lobecorp.amita_weapon.description",
					"The monk's staff can find water and ward off beasts. Its rings carry a wish for spiritual discipline.",
					"僧杖能探水驱兽，杖环寄托修行的愿望。"))
			.level(DangerLevel.WAW)
			.damage(3.5F)
			.speed(2.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> LAMP = register("Lamp", "目灯", new EgoWeaponItem.Builder("lamp_weapon", EgoWeaponSkills.LAMP_ATTACK, EgoWeaponSkills.LAMP_AIM)
			.description(TranslationRegistry.register("item.lobecorp.lamp_weapon.description",
					"An eye grows for every life saved. The weapon bears witness to Big Bird's pride.",
					"每救一命便添一眼，武器显露大鸟的自豪。"))
			.level(DangerLevel.WAW)
			.damage(24.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.fromLegacy(3, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> GREEN_STEM = register("Green Stem", "绿色枝干", new EgoWeaponItem.Builder("green_stem_weapon", EgoWeaponSkills.GREEN_STEM_ATTACK, EgoWeaponSkills.GREEN_STEM_AIM)
			.description(TranslationRegistry.register("item.lobecorp.green_stem_weapon.description",
					"When no one came, the branches and leaves grew wild and their bitterness turned lethal.",
					"无人赴约后，疯长枝叶凝成致命怨毒。"))
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> SPORE = register("Spore", "荧光菌孢", new EgoWeaponItem.Builder("spore_weapon", EgoWeaponSkills.SPORE_ATTACK, EgoWeaponSkills.SPORE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.spore_weapon.description",
					"The spore spear tames its wielder with an attachment so subtle they hardly notice it.",
					"孢子长矛以难以察觉的依恋驯服持有者。"))
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_SPORE));

	DeferredItem<EgoWeaponItem> HEAVEN = register("Heaven", "穿刺极乐", new EgoWeaponItem.Builder("heaven_weapon", EgoWeaponSkills.HEAVEN_ATTACK, EgoWeaponSkills.HEAVEN_AIM)
			.description(TranslationRegistry.register("item.lobecorp.heaven_weapon.description",
					"A steady gaze keeps its wings spread. Through that opening slips a heaven all its own.",
					"凝视能维系它的展翼，独有的天堂从中钻入。"))
			.level(DangerLevel.WAW)
			.damage(10.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 0, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> DIFFRACTION = register("Diffraction", "虚无衍射体", new EgoWeaponItem.Builder("diffraction_weapon", EgoWeaponSkills.DIFFRACTION_ATTACK, EgoWeaponSkills.DIFFRACTION_AIM)
			.description(TranslationRegistry.register("item.lobecorp.diffraction_weapon.description",
					"The weapon is nearly invisible. Misjudge its reach and someone may get hurt.",
					"武器几乎无形，错判挥击距离容易伤人。"))
			.level(DangerLevel.WAW)
			.damage(16.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL)));

	DeferredItem<EgoWeaponItem> MIMICRY = register("Mimicry", "拟态", new EgoWeaponItem.Builder("mimicry_weapon", MimicryWeaponSkills.ATTACK, MimicryWeaponSkills.GUARD)
			.description(TranslationRegistry.register("item.lobecorp.mimicry_weapon.description",
					"Its strange eye is a chilling imitation of a human one. The weapon comes down with startling force.",
					"拙劣仿人的怪眼令人发寒，挥落却力道惊人。"))
			.level(DangerLevel.ALEPH)
			.damage(12.0F)
			.speed(1.7)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new SkillAttackDefinition(4.0, MimicryWeaponSkills.ATTACK, MimicryWeaponSkills.GUARD))
			.component(new MimicryOperations())
			.component(EgoWeaponHeldAnimations.MIMICRY)
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new LifestealComponent(.25F)));

	DeferredItem<EgoWeaponItem> JUSTITIA = register("Justitia", "正义裁决者", new EgoWeaponItem.Builder("justitia_weapon", EgoWeaponSkills.JUSTITIA_ATTACK, EgoWeaponSkills.JUSTITIA_AIM)
			.description(TranslationRegistry.register("item.lobecorp.justitia_weapon.description",
					"Long Bird weighs even the slightest sin. The weapon wound in bandages carries on its likeness.",
					"长鸟能称量微小的罪，绷带武器继承其意象。"))
			.level(DangerLevel.ALEPH)
			.damage(3.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 5, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(5))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> PARADISE_LOST = register("Paradise Lost", "失乐园", new EgoWeaponItem.Builder("paradise_lost_weapon", EgoWeaponSkills.PARADISE_LOST_ATTACK, EgoWeaponSkills.PARADISE_LOST_AIM)
			.description(TranslationRegistry.register("item.lobecorp.paradise_lost_weapon.description",
					"A voice from the end of all things opens the door to those who yearn for grace.",
					"来自终末的声音为渴求恩赐的人开启门扉。"))
			.level(DangerLevel.ALEPH)
			.damage(24.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(5, 5, 5, 5, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(80.0, ParadiseLostItem.SHOT,
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new RecoveryOnHitComponent(2, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_PARADISE_LOST)
			.pending(EquipmentMigrationTranslationKeys.GROUND_SPIKE_TIMING), ParadiseLostItem::new);

	DeferredItem<EgoWeaponItem> TWILIGHT = register("Twilight", "薄暝", new EgoWeaponItem.Builder("twilight_weapon", EgoWeaponSkills.TWILIGHT_ATTACK, EgoWeaponSkills.TWILIGHT_AIM)
			.description(TranslationRegistry.register("item.lobecorp.twilight_weapon.description",
					"The eye, the scales, and the beak carry a wish to protect the Black Forest.",
					"眼、天平与喙寄托保护黑森林的愿望。"))
			.level(DangerLevel.ALEPH)
			.damage(14.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.builder()
					.atLeast(Target.FORTITUDE, Scale.EFFECTIVE_VALUE, TWILIGHT_REQUIRED_VIRTUE_POINTS)
					.atLeast(Target.PRUDENCE, Scale.EFFECTIVE_VALUE, TWILIGHT_REQUIRED_VIRTUE_POINTS)
					.atLeast(Target.TEMPERANCE, Scale.EFFECTIVE_VALUE, TWILIGHT_REQUIRED_VIRTUE_POINTS)
					.atLeast(Target.JUSTICE, Scale.EFFECTIVE_VALUE, TWILIGHT_REQUIRED_VIRTUE_POINTS)
					.build())
			.damageTypes(new WeaponDamageTypes(
					List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL),
					WeaponDamageTypes.Selection.SIMULTANEOUS))
			.attack(new MeleeAttackDefinition(6.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EgoEquipmentTranslationKeys.PENDING_TWILIGHT));

	DeferredItem<EgoWeaponItem> GOLD_RUSH = register("Gold Rush", "闪金冲锋", new EgoWeaponItem.Builder("gold_rush_weapon", EgoWeaponSkills.GOLD_RUSH_ATTACK, EgoWeaponSkills.GOLD_RUSH_AIM)
			.description(TranslationRegistry.register("item.lobecorp.gold_rush_weapon.description",
					"This old weapon predates the day greed took shape. It urges its wielder to give in to instinct.",
					"贪欲凝形前的旧武器鼓励持有者放任本能。"))
			.level(DangerLevel.ALEPH)
			.damage(5.5F)
			.speed(1.5)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new GoldRushComponent(.1F, 240, 2400))
			.pending(EquipmentMigrationTranslationKeys.WORK_ATTRIBUTES)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> SMILE = register("Smile", "笑靥", new EgoWeaponItem.Builder("smile_weapon", EgoWeaponSkills.SMILE_ATTACK, EgoWeaponSkills.SMILE_AIM)
			.description(TranslationRegistry.register("item.lobecorp.smile_weapon.description",
					"Pale faces crowd around a gaping mouth. When the weapon swings, the mouth devours its target.",
					"惨白面孔围着大嘴，挥击时大嘴吞噬目标。"))
			.level(DangerLevel.ALEPH)
			.damage(13.0F)
			.speed(1.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 5, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new ChanceAttackComponent(.3F, List.of(new DamageRoll(35, 45),
					DamageRoll.fixed(4), DamageRoll.fixed(4), DamageRoll.fixed(4), DamageRoll.fixed(4), DamageRoll.fixed(4)),
					List.of()))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new SmileKillComponent())
			.pending(EgoEquipmentTranslationKeys.PENDING_SMILE)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> CENSORED = register("Censored", "CENSORED", new EgoWeaponItem.Builder("censored_weapon", EgoWeaponSkills.CENSORED_ATTACK, EgoWeaponSkills.CENSORED_AIM)
			.description(TranslationRegistry.register("item.lobecorp.censored_weapon.description",
					"The weapon's capabilities are obscured. Looking at it for too long turns the stomach.",
					"武器能力被遮蔽，久看就令人作呕。"))
			.level(DangerLevel.ALEPH)
			.damage(9.0F)
			.speed(1.5)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(2))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new HurtRecoveryComponent(.4F))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> SOUND_OF_A_STAR = register("Sound Of A Star", "新星之声", new EgoWeaponItem.Builder("sound_of_a_star_weapon", EgoWeaponSkills.SOUND_OF_A_STAR_ATTACK, EgoWeaponSkills.SOUND_OF_A_STAR_AIM)
			.description(TranslationRegistry.register("item.lobecorp.sound_of_a_star_weapon.description",
					"Despair gathers into a bright star. In its warm light, all things seem equal.",
					"绝望聚成明亮星体，暖光让万物看似平等。"))
			.level(DangerLevel.ALEPH)
			.damage(9.0F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(0, 5, 5, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(25.0, new ProjectileShotComponent(10, 5, true, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RationalityAttackComponent(
					List.of(new DamageRoll(8, 12), new DamageRoll(9, 11), new DamageRoll(11, 16)), .3F, .6F))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.HOSTILE))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING)
			.pending(EquipmentMigrationTranslationKeys.STAR_TARGET_AND_THRESHOLDS));

	DeferredItem<EgoWeaponItem> PINK = register("Pink", "粉红军备", new EgoWeaponItem.Builder("pink_weapon", EgoWeaponSkills.PINK_ATTACK, EgoWeaponSkills.PINK_AIM)
			.description(TranslationRegistry.register("item.lobecorp.pink_weapon.description",
					"There is something unsettling about the peace this soft pink gun promises.",
					"柔和的粉色与枪支许诺的和平形成张力。"))
			.level(DangerLevel.ALEPH)
			.damage(22.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 5, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(35.0, new ProjectileShotComponent(10, 6, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.pending(EquipmentMigrationTranslationKeys.PINK_PREPARATION));

	DeferredItem<EgoWeaponItem> ADORATION = register("Adoration", "爱慕", new EgoWeaponItem.Builder("adoration_weapon", EgoWeaponSkills.ADORATION_ATTACK, EgoWeaponSkills.ADORATION_AIM)
			.description(TranslationRegistry.register("item.lobecorp.adoration_weapon.description",
					"The container holds slime left over from a failed experiment.",
					"容器盛放失败实验遗留的黏液。"))
			.level(DangerLevel.ALEPH)
			.damage(33.0F)
			.speed(3.47)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 5, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(15.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/adoration"), LcDamageType.EROSION, 2, 20, 100))
			.component(new SlowOnHitComponent(100)));

	private static DeferredItem<EgoWeaponItem> register(String english, String chinese, EgoWeaponItem.Builder builder) {
		return LcItems.register(REGISTER, builder.id(), english, chinese, builder.factory());
	}

	private static DeferredItem<EgoWeaponItem> registerSolemn(String english, String chinese, EgoWeaponItem.Builder builder) {
		var factory = builder.component(NoRangedKnockbackComponent.INSTANCE).factory();
		return LcItems.register(REGISTER, builder.id(), english, chinese, factory, properties -> properties.component(
				DataComponents.USE_EFFECTS, new UseEffects(UseEffects.DEFAULT.canSprint(), UseEffects.DEFAULT.interactVibrations(), 0.5F)));
	}

	private static DeferredItem<EgoCrossbowItem> registerCrossbow(String english, String chinese, EgoWeaponItem.Builder builder) {
		return LcItems.register(REGISTER, builder.id(), english, chinese, builder.crossbowFactory());
	}

	private static DeferredItem<EgoWeaponItem> register(String english, String chinese, EgoWeaponItem.Builder builder,
	                                                    BiFunction<Item.Properties, List<IWeaponComponent>, ? extends EgoWeaponItem> constructor) {
		return LcItems.register(REGISTER, builder.id(), english, chinese, builder.factory(constructor));
	}

	static void init(IEventBus bus) {
		EquipmentLinks.PINK.bind((wearer, weapon) -> weapon.is(PINK.get()));
		EquipmentLinks.COMPREHENSION_TETH.bind((wearer, weapon) -> weapon.is(COMPREHENSION_TETH.get()));
		EquipmentLinks.COMPREHENSION_HE.bind((wearer, weapon) -> weapon.is(COMPREHENSION_HE.get()));
		EquipmentLinks.SANGUINE_DESIRE.bind((wearer, weapon) -> weapon.is(SANGUINE_DESIRE.get()));
		EquipmentLinks.MAGIC_BULLET.bind((wearer, weapon) -> ModContributions.active() == null && weapon.is(MAGIC_BULLET.get()));
		EquipmentLinks.GREEN_STEM.bind((wearer, weapon) -> weapon.is(GREEN_STEM.get()));
		REGISTER.register(bus);
	}
}
