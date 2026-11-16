package org.unitego.lobecorp.registry.world.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.registry.particle.EgoEquipmentParticleTypes;
import org.unitego.lobecorp.registry.sound.EgoEquipmentSoundEvents;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentMigrationTranslationKeys;
import org.unitego.lobecorp.registry.world.entity.skill.EgoEquipmentSkills;
import org.unitego.lobecorp.registry.world.entity.skill.EgoWeaponSkills;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.component.equipment.*;
import org.unitego.lobecorp.world.item.equipment.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoCrossbowItem;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.equipment.weapon.ParadiseLostItem;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public interface EgoWeaponItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);

	Supplier<SoundEvent> SHOT = () -> SoundEvents.CROSSBOW_SHOOT;
	IWeaponAttackAnimation SOLEMN_LAMENT_ANIMATION = new PairedWeaponAnimation(
			EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_FIRE, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_DOUBLE_FIRE);
	WeaponHeldAnimations SOLEMN_LAMENT_HELD_ANIMATIONS = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_IDLE, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_RUN)
			.mirrored(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_RUN_MIRRORED)
			.paired(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_DOUBLE_IDLE, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_DOUBLE_RUN)
			.referenceSpeed(0.28)
			.build();
	WeaponHeldAnimations LOVE_AND_HATE_HELD_ANIMATIONS = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK)
			.mirrored(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK_MIRRORED)
			.referenceSpeed(0.215)
			.build();
	WeaponHeldAnimations MAGIC_BULLET_HELD_ANIMATIONS = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.MAGIC_BULLET_IDLE, EgoWeaponAnimationDefinitions.MAGIC_BULLET_RUN)
			.mirrored(EgoWeaponAnimationDefinitions.MAGIC_BULLET_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.MAGIC_BULLET_RUN_MIRRORED)
			.referenceSpeed(0.28)
			.build();

	DeferredItem<EgoWeaponItem> SODA = register("Soda", "美味苏打", new EgoWeaponItem.Builder("soda_weapon", EgoWeaponSkills.SODA_ATTACK, EgoWeaponSkills.SODA_AIM)
			.level(DangerLevel.ZAYIN)
			.damage(0.667F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> PENITENCE = register("Penitence", "忏悔", new EgoWeaponItem.Builder("penitence_weapon", EgoWeaponSkills.PENITENCE_ATTACK, EgoWeaponSkills.PENITENCE_AIM)
			.level(DangerLevel.ZAYIN)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> WINGBEAT = register("Wingbeat", "翅振", new EgoWeaponItem.Builder("wingbeat_weapon", EgoWeaponSkills.WINGBEAT_ATTACK, EgoWeaponSkills.WINGBEAT_AIM)
			.level(DangerLevel.ZAYIN)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> COMPREHENSION_TETH = register("Comprehension Teth", "理解", new EgoWeaponItem.Builder("comprehension_teth_weapon", EgoWeaponSkills.COMPREHENSION_TETH_ATTACK, EgoWeaponSkills.COMPREHENSION_TETH_AIM)
			.level(DangerLevel.TETH)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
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
			.component(WeaponVisuals.noneVisuals())
			.component(new ToolActionComponent(ToolActionComponent.Kind.SWORD, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_COMPREHENSION_HE));

	DeferredItem<EgoWeaponItem> FOURTH_MATCH_FLAME = register("Fourth Match Flame", "终末火柴之光", new EgoWeaponItem.Builder("fourth_match_flame_weapon", EgoWeaponSkills.FOURTH_MATCH_FLAME_ATTACK, EgoWeaponSkills.FOURTH_MATCH_FLAME_AIM)
			.level(DangerLevel.TETH)
			.damage(25.0F)
			.speed(5.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> SOLITUDE = register("Solitude", "孤独", new EgoWeaponItem.Builder("solitude_weapon", EgoWeaponSkills.SOLITUDE_ATTACK, EgoWeaponSkills.SOLITUDE_AIM)
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> BEAK = register("Beak", "小喙", new EgoWeaponItem.Builder("beak_weapon", EgoWeaponSkills.BEAK_ATTACK, EgoWeaponSkills.BEAK_AIM)
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> TODAY_IS_EXPRESSION = register("Today Is Expression", "此刻的神色", new EgoWeaponItem.Builder("today_is_expression_weapon", EgoWeaponSkills.TODAY_IS_EXPRESSION_ATTACK, EgoWeaponSkills.TODAY_IS_EXPRESSION_AIM)
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> TOUGH = register("Tough", "谢顶之灾", new EgoWeaponItem.Builder("tough_weapon", EgoWeaponSkills.TOUGH_ATTACK, EgoWeaponSkills.TOUGH_AIM)
			.level(DangerLevel.TETH)
			.damage(3.0F)
			.speed(0.667)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(7.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_TOUGH));

	DeferredItem<EgoWeaponItem> ENGULFING_DREAM = register("Engulfing Dream", "迷魂梦境", new EgoWeaponItem.Builder("engulfing_dream_weapon", EgoWeaponSkills.ENGULFING_DREAM_ATTACK, EgoWeaponSkills.ENGULFING_DREAM_AIM)
			.level(DangerLevel.TETH)
			.damage(1.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(8.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> CHERRY_BLOSSOMS = register("Cherry Blossoms", "落樱", new EgoWeaponItem.Builder("cherry_blossoms_weapon", EgoWeaponSkills.CHERRY_BLOSSOMS_ATTACK, EgoWeaponSkills.CHERRY_BLOSSOMS_AIM)
			.level(DangerLevel.TETH)
			.damage(1.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(5.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> RED_EYES = register("Red Eyes", "赤瞳", new EgoWeaponItem.Builder("red_eyes_weapon", EgoWeaponSkills.RED_EYES_ATTACK, EgoWeaponSkills.RED_EYES_AIM)
			.level(DangerLevel.TETH)
			.damage(8.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.RED_EYES_COMBAT_SPEED));

	DeferredItem<EgoWeaponItem> RED_EYES_TACHI = register("Red Eyes Tachi", "赤瞳-太刀", new EgoWeaponItem.Builder("red_eyes_tachi_weapon", EgoWeaponSkills.RED_EYES_TACHI_ATTACK, EgoWeaponSkills.RED_EYES_TACHI_AIM)
			.level(DangerLevel.TETH)
			.damage(8.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.huntingVisuals())
			.component(new ToolActionComponent(ToolActionComponent.Kind.SWORD, 2))
			.component(new HuntingComponent(10, 100))
			.pending(EgoEquipmentTranslationKeys.PENDING_RED_EYES_TACHI)
			.pending(EquipmentMigrationTranslationKeys.HUNTING_DISPLAY));

	DeferredItem<EgoWeaponItem> HORN = register("Horn", "犄角", new EgoWeaponItem.Builder("horn_weapon", EgoWeaponSkills.HORN_ATTACK, EgoWeaponSkills.HORN_AIM)
			.level(DangerLevel.TETH)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> WRIST_CUTTER = register("Wrist Cutter", "割腕者", new EgoWeaponItem.Builder("wrist_cutter_weapon", EgoWeaponSkills.WRIST_CUTTER_ATTACK, EgoWeaponSkills.WRIST_CUTTER_AIM)
			.level(DangerLevel.TETH)
			.damage(2.5F)
			.speed(2.4)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.geoVisuals()));

	DeferredItem<EgoWeaponItem> REGRET = register("Regret", "悔恨", new EgoWeaponItem.Builder("regret_weapon", EgoWeaponSkills.REGRET_ATTACK, EgoWeaponSkills.REGRET_AIM)
			.level(DangerLevel.TETH)
			.damage(15.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> FRAGMENTS_FROM_SOMEWHERE = register("Fragments From Somewhere", "彼方的裂片", new EgoWeaponItem.Builder("fragments_from_somewhere_weapon", EgoWeaponSkills.FRAGMENTS_FROM_SOMEWHERE_ATTACK, EgoWeaponSkills.FRAGMENTS_FROM_SOMEWHERE_AIM)
			.level(DangerLevel.TETH)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.FRAGMENTS_COMBAT_BOUNDARY));

	DeferredItem<EgoWeaponItem> LANTERN = register("Lantern", "诱捕幻灯", new EgoWeaponItem.Builder("lantern_weapon", EgoWeaponSkills.LANTERN_ATTACK, EgoWeaponSkills.LANTERN_AIM)
			.level(DangerLevel.TETH)
			.damage(15.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> SO_CUTE = register("So Cute", "超特么可爱！！！", new EgoWeaponItem.Builder("so_cute_weapon", EgoWeaponSkills.SO_CUTE_ATTACK, EgoWeaponSkills.SO_CUTE_AIM)
			.level(DangerLevel.TETH)
			.damage(5.0F)
			.speed(4.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> STANDARD_TRAINING_EGO = register("Standard Training Ego", "教学用E.G.O武器", new EgoWeaponItem.Builder("standard_training_ego_weapon", EgoWeaponSkills.STANDARD_TRAINING_EGO_ATTACK, EgoWeaponSkills.STANDARD_TRAINING_EGO_AIM)
			.level(DangerLevel.TETH)
			.damage(6.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoCrossbowItem> SCREAMING_WEDGE = registerCrossbow("Screaming Wedge", "刺耳嚎叫", new EgoWeaponItem.Builder("screaming_wedge_weapon", EgoWeaponSkills.SCREAMING_WEDGE_ATTACK, EgoWeaponSkills.SCREAMING_WEDGE_AIM)
			.level(DangerLevel.HE)
			.damage(12.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> HARMONY = register("Harmony", "谐奏放射器", new EgoWeaponItem.Builder("harmony_weapon", EgoWeaponSkills.HARMONY_ATTACK, EgoWeaponSkills.HARMONY_AIM)
			.level(DangerLevel.HE)
			.damage(40.0F)
			.speed(5.0)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_HARMONY));

	DeferredItem<EgoWeaponItem> LAETITIA = register("Laetitia", "蕾蒂希娅", new EgoWeaponItem.Builder("laetitia_weapon", EgoWeaponSkills.LAETITIA_ATTACK, EgoWeaponSkills.LAETITIA_AIM)
			.level(DangerLevel.HE)
			.damage(5.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> SYRINX = register("Syrinx", "泣婴", new EgoWeaponItem.Builder("syrinx_weapon", EgoWeaponSkills.SYRINX_ATTACK, EgoWeaponSkills.SYRINX_AIM)
			.level(DangerLevel.HE)
			.damage(3.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, new ProjectileShotComponent(10, 3, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.iconVisuals()));

	DeferredItem<EgoWeaponItem> GRINDER_MK4 = register("Grinder Mk4", "粉碎机Mk4", new EgoWeaponItem.Builder("grinder_mk4_weapon", EgoWeaponSkills.GRINDER_MK4_ATTACK, EgoWeaponSkills.GRINDER_MK4_AIM)
			.level(DangerLevel.HE)
			.damage(1.5F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(6))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> OUR_GALAXY = register("Our Galaxy", "小小银河", new EgoWeaponItem.Builder("our_galaxy_weapon", EgoWeaponSkills.OUR_GALAXY_ATTACK, EgoWeaponSkills.OUR_GALAXY_AIM)
			.level(DangerLevel.HE)
			.damage(11.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(8.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> LIFE_FOR_A_DAREDEVIL = register("Life For A Daredevil", "决死之心", new EgoWeaponItem.Builder("life_for_a_daredevil_weapon", EgoWeaponSkills.LIFE_FOR_A_DAREDEVIL_ATTACK, EgoWeaponSkills.LIFE_FOR_A_DAREDEVIL_AIM)
			.level(DangerLevel.HE)
			.damage(8.0F)
			.speed(1.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 2, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new SkillAttackDefinition(4.0, EgoEquipmentSkills.LIFE_FOR_A_DAREDEVIL,
					EgoEquipmentSkills.LIFE_FOR_A_DAREDEVIL_SPECIAL))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(new WeaponVisuals(true, true, false,
					List.of("attack", "attack1", "attack2", "attack3", "attack4", "special_attack"))));

	DeferredItem<EgoWeaponItem> GAZE = register("Gaze", "凝视", new EgoWeaponItem.Builder("gaze_weapon", EgoWeaponSkills.GAZE_ATTACK, EgoWeaponSkills.GAZE_AIM)
			.level(DangerLevel.HE)
			.damage(3.0F)
			.speed(2.9)
			.requirements(VirtueRequirements.fromLegacy(0, 2, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(9))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/gaze"), LcDamageType.PHYSICS, 2, 20, 100))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> PLEASURE = register("Pleasure", "因乐癫狂", new EgoWeaponItem.Builder("pleasure_weapon", EgoWeaponSkills.PLEASURE_ATTACK, EgoWeaponSkills.PLEASURE_AIM)
			.level(DangerLevel.HE)
			.damage(2.5F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/pleasure"), LcDamageType.SPIRIT, 2, 20, 100)));

	DeferredItem<EgoWeaponItem> BEAR_PAWS = register("Bear Paws", "熊熊抱", new EgoWeaponItem.Builder("bear_paws_weapon", EgoWeaponSkills.BEAR_PAWS_ATTACK, EgoWeaponSkills.BEAR_PAWS_AIM)
			.level(DangerLevel.HE)
			.damage(7.0F)
			.speed(4.0)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> SANGUINE_DESIRE = register("Sanguine Desire", "血之渴望", new EgoWeaponItem.Builder("sanguine_desire_weapon", EgoWeaponSkills.SANGUINE_DESIRE_ATTACK, EgoWeaponSkills.SANGUINE_DESIRE_AIM)
			.level(DangerLevel.HE)
			.damage(6.0F)
			.speed(1.0)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new ToolActionComponent(ToolActionComponent.Kind.AXE, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_SANGUINE_DESIRE)
			.pending(EquipmentMigrationTranslationKeys.AXE_NEGATIVE_MINING_SPEED));

	DeferredItem<EgoWeaponItem> LOGGING = register("Logging", "伐木者", new EgoWeaponItem.Builder("logging_weapon", EgoWeaponSkills.LOGGING_ATTACK, EgoWeaponSkills.LOGGING_AIM)
			.level(DangerLevel.HE)
			.damage(17.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> FROST_SPLINTER = register("Frost Splinter", "霜之碎片", new EgoWeaponItem.Builder("frost_splinter_weapon", EgoWeaponSkills.FROST_SPLINTER_ATTACK, EgoWeaponSkills.FROST_SPLINTER_AIM)
			.level(DangerLevel.HE)
			.damage(7.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new SlowOnHitComponent(60)));

	DeferredItem<EgoWeaponItem> CHRISTMAS = register("Christmas", "悲惨圣诞", new EgoWeaponItem.Builder("christmas_weapon", EgoWeaponSkills.CHRISTMAS_ATTACK, EgoWeaponSkills.CHRISTMAS_AIM)
			.level(DangerLevel.HE)
			.damage(12.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> HARVEST = register("Harvest", "猎头长耙", new EgoWeaponItem.Builder("harvest_weapon", EgoWeaponSkills.HARVEST_ATTACK, EgoWeaponSkills.HARVEST_AIM)
			.level(DangerLevel.HE)
			.damage(8.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.NONE)
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> HORNET = register("Hornet", "黄蜂", new EgoWeaponItem.Builder("hornet_weapon", EgoWeaponSkills.HORNET_ATTACK, EgoWeaponSkills.HORNET_AIM)
			.level(DangerLevel.WAW)
			.damage(7.5F)
			.speed(1.0)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoCrossbowItem> FAINT_AROMA = registerCrossbow("Faint Aroma", "余香", new EgoWeaponItem.Builder("faint_aroma_weapon", EgoWeaponSkills.FAINT_AROMA_ATTACK, EgoWeaponSkills.FAINT_AROMA_AIM)
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> EXUVIAE = register("Exuviae", "脱落之皮", new EgoWeaponItem.Builder("exuviae_weapon", EgoWeaponSkills.EXUVIAE_ATTACK, EgoWeaponSkills.EXUVIAE_AIM)
			.level(DangerLevel.WAW)
			.damage(42.5F)
			.speed(5.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 0, 4))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(12.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_EXUVIAE));

	DeferredItem<EgoCrossbowItem> HYPOCRISY = registerCrossbow("Hypocrisy", "伪善", new EgoWeaponItem.Builder("hypocrisy_weapon", EgoWeaponSkills.HYPOCRISY_ATTACK, EgoWeaponSkills.HYPOCRISY_AIM)
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new NativeCrossbowAttackDefinition(17.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> IN_THE_NAME_OF_LOVE_AND_HATE = register("In The Name Of Love And Hate", "以爱与恨之名", new EgoWeaponItem.Builder("in_the_name_of_love_and_hate_weapon", EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_ATTACK, EgoWeaponSkills.IN_THE_NAME_OF_LOVE_AND_HATE_AIM)
			.component(new FixedWeaponAnimation(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_STAFF_TO_PISTOL))
			.component(LOVE_AND_HATE_HELD_ANIMATIONS)
			.level(DangerLevel.WAW)
			.damage(6.5F)
			.speed(0.83)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 3, 4))
			.damageTypes(new WeaponDamageTypes(
					List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL),
					WeaponDamageTypes.Selection.RANDOM))
			.attack(new RangedAttackDefinition(80.0, new ProjectileShotComponent(10, 10, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.geoIconVisuals())
			.component(new PlayerChannelRecoveryComponent())
			.pending(EquipmentMigrationTranslationKeys.LOVE_AND_HATE_RECOVERY_MAPPING));

	DeferredItem<EgoWeaponItem> CRIMSON_SCAR = register("Crimson Scar", "猩红创痕", new EgoWeaponItem.Builder("crimson_scar_weapon", EgoWeaponSkills.CRIMSON_SCAR_ATTACK, EgoWeaponSkills.CRIMSON_SCAR_AIM)
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.53)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 3, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new LowHealthDamageComponent(.5F, false, 1.5F)));

	DeferredItem<EgoWeaponItem> COBALT_SCAR = register("Cobalt Scar", "郁蓝创痕", new EgoWeaponItem.Builder("cobalt_scar_weapon", EgoWeaponSkills.COBALT_SCAR_ATTACK, EgoWeaponSkills.COBALT_SCAR_AIM)
			.level(DangerLevel.WAW)
			.damage(15.0F)
			.speed(1.83)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 3, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new LowHealthDamageComponent(.5F, true, 1.5F))
			.pending(EgoEquipmentTranslationKeys.PENDING_COBALT_SCAR));

	DeferredItem<EgoWeaponItem> SOLEMN_LAMENT_BLACK = registerAmbidextrous("Solemn Lament Black", "圣宣-黑", new EgoWeaponItem.Builder("solemn_lament_black_weapon", EgoWeaponSkills.SOLEMN_LAMENT_BLACK_ATTACK, EgoWeaponSkills.SOLEMN_LAMENT_BLACK_AIM)
			.component(SOLEMN_LAMENT_ANIMATION)
			.component(SOLEMN_LAMENT_HELD_ANIMATIONS)
			.level(DangerLevel.WAW)
			.damage(2.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 3, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, new HitscanShotComponent(false,
					EgoEquipmentParticleTypes.SOLEMN_LAMENT_BUTTERFLY_BLACK::get),
					RangedAttackDefinition.HandPolicy.BOTH, false, EgoEquipmentSoundEvents.SOLEMN_BLACK::get))
			.pending(EquipmentMigrationTranslationKeys.HITSCAN_TARGET_ORDER)
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.geoIconVisuals()));

	DeferredItem<EgoWeaponItem> SOLEMN_LAMENT_WHITE = registerAmbidextrous("Solemn Lament White", "圣宣-白", new EgoWeaponItem.Builder("solemn_lament_white_weapon", EgoWeaponSkills.SOLEMN_LAMENT_WHITE_ATTACK, EgoWeaponSkills.SOLEMN_LAMENT_WHITE_AIM)
			.component(SOLEMN_LAMENT_ANIMATION)
			.component(SOLEMN_LAMENT_HELD_ANIMATIONS)
			.level(DangerLevel.WAW)
			.damage(2.0F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 3, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(10.0, new HitscanShotComponent(false,
					EgoEquipmentParticleTypes.SOLEMN_LAMENT_BUTTERFLY_WHITE::get),
					RangedAttackDefinition.HandPolicy.BOTH, false, EgoEquipmentSoundEvents.SOLEMN_WHITE::get))
			.pending(EquipmentMigrationTranslationKeys.HITSCAN_TARGET_ORDER)
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.geoIconVisuals()));

	DeferredItem<EgoWeaponItem> MAGIC_BULLET = register("Magic Bullet", "魔弹", new EgoWeaponItem.Builder("magic_bullet_weapon", EgoWeaponSkills.MAGIC_BULLET_ATTACK, EgoWeaponSkills.MAGIC_BULLET_AIM)
			.component(new FixedWeaponAnimation(EgoWeaponAnimationDefinitions.MAGIC_BULLET_FIRE))
			.component(MAGIC_BULLET_HELD_ANIMATIONS)
			.level(DangerLevel.WAW)
			.damage(21.0F)
			.speed(2.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(50.0, new ProjectileShotComponent(10, 100, true, .75F, true),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, true, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.geoIconVisuals()));

	DeferredItem<EgoWeaponItem> BLACK_SWAN = register("Black Swan", "黑天鹅", new EgoWeaponItem.Builder("black_swan_weapon", EgoWeaponSkills.BLACK_SWAN_ATTACK, EgoWeaponSkills.BLACK_SWAN_AIM)
			.level(DangerLevel.WAW)
			.damage(6.0F)
			.speed(1.63)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(2))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_BLACK_SWAN)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> ECSTASY = register("Ecstasy", "沉醉", new EgoWeaponItem.Builder("ecstasy_weapon", EgoWeaponSkills.ECSTASY_ATTACK, EgoWeaponSkills.ECSTASY_AIM)
			.level(DangerLevel.WAW)
			.damage(3.0F)
			.speed(0.83)
			.requirements(VirtueRequirements.fromLegacy(2, 0, 0, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(10.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> THE_SWORD_SHARPENED_WITH_TEARS = register("The Sword Sharpened With Tears", "盈泪之剑", new EgoWeaponItem.Builder("the_sword_sharpened_with_tears_weapon", EgoWeaponSkills.THE_SWORD_SHARPENED_WITH_TEARS_ATTACK, EgoWeaponSkills.THE_SWORD_SHARPENED_WITH_TEARS_AIM)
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
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> FEATHER_OF_HONOR = register("Feather Of Honor", "荣耀之羽", new EgoWeaponItem.Builder("feather_of_honor_weapon", EgoWeaponSkills.FEATHER_OF_HONOR_ATTACK, EgoWeaponSkills.FEATHER_OF_HONOR_AIM)
			.level(DangerLevel.WAW)
			.damage(4.5F)
			.speed(0.5)
			.requirements(VirtueRequirements.fromLegacy(3, 0, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(15.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> DISCORD = register("Discord", "不和", new EgoWeaponItem.Builder("discord_weapon", EgoWeaponSkills.DISCORD_ATTACK, EgoWeaponSkills.DISCORD_AIM)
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
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> MOONLIGHT = register("Moonlight", "月光", new EgoWeaponItem.Builder("moonlight_weapon", EgoWeaponSkills.MOONLIGHT_ATTACK, EgoWeaponSkills.MOONLIGHT_AIM)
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
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_MOONLIGHT)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> AMITA = register("Amita", "无量", new EgoWeaponItem.Builder("amita_weapon", EgoWeaponSkills.AMITA_ATTACK, EgoWeaponSkills.AMITA_AIM)
			.level(DangerLevel.WAW)
			.damage(3.5F)
			.speed(2.33)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> LAMP = register("Lamp", "目灯", new EgoWeaponItem.Builder("lamp_weapon", EgoWeaponSkills.LAMP_ATTACK, EgoWeaponSkills.LAMP_AIM)
			.level(DangerLevel.WAW)
			.damage(24.0F)
			.speed(1.15)
			.requirements(VirtueRequirements.fromLegacy(3, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(5.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> GREEN_STEM = register("Green Stem", "绿色枝干", new EgoWeaponItem.Builder("green_stem_weapon", EgoWeaponSkills.GREEN_STEM_ATTACK, EgoWeaponSkills.GREEN_STEM_AIM)
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 3, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> SPORE = register("Spore", "荧光菌孢", new EgoWeaponItem.Builder("spore_weapon", EgoWeaponSkills.SPORE_ATTACK, EgoWeaponSkills.SPORE_AIM)
			.level(DangerLevel.WAW)
			.damage(12.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 2, 0, 2))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_SPORE));

	DeferredItem<EgoWeaponItem> HEAVEN = register("Heaven", "穿刺极乐", new EgoWeaponItem.Builder("heaven_weapon", EgoWeaponSkills.HEAVEN_ATTACK, EgoWeaponSkills.HEAVEN_AIM)
			.level(DangerLevel.WAW)
			.damage(10.0F)
			.speed(1.2)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 0, 3))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> DIFFRACTION = register("Diffraction", "虚无衍射体", new EgoWeaponItem.Builder("diffraction_weapon", EgoWeaponSkills.DIFFRACTION_ATTACK, EgoWeaponSkills.DIFFRACTION_AIM)
			.level(DangerLevel.WAW)
			.damage(16.0F)
			.speed(1.6)
			.requirements(VirtueRequirements.fromLegacy(0, 3, 0, 0, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals()));

	DeferredItem<EgoWeaponItem> MIMICRY = register("Mimicry", "拟态", new EgoWeaponItem.Builder("mimicry_weapon", EgoWeaponSkills.MIMICRY_ATTACK, EgoWeaponSkills.MIMICRY_AIM)
			.level(DangerLevel.ALEPH)
			.damage(12.0F)
			.speed(1.7)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new LifestealComponent(.25F)));

	DeferredItem<EgoWeaponItem> JUSTITIA = register("Justitia", "正义裁决者", new EgoWeaponItem.Builder("justitia_weapon", EgoWeaponSkills.JUSTITIA_ATTACK, EgoWeaponSkills.JUSTITIA_AIM)
			.level(DangerLevel.ALEPH)
			.damage(3.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 0, 5, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(4.0))
			.component(new RepeatedAttackComponent(5))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> PARADISE_LOST = register("Paradise Lost", "失乐园", new EgoWeaponItem.Builder("paradise_lost_weapon", EgoWeaponSkills.PARADISE_LOST_ATTACK, EgoWeaponSkills.PARADISE_LOST_AIM)
			.level(DangerLevel.ALEPH)
			.damage(24.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(5, 5, 5, 5, 0))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.THE_SOUL), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(80.0, ParadiseLostItem.SHOT,
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.iconVisuals())
			.component(new RecoveryOnHitComponent(2, 4))
			.pending(EgoEquipmentTranslationKeys.PENDING_PARADISE_LOST)
			.pending(EquipmentMigrationTranslationKeys.GROUND_SPIKE_TIMING), ParadiseLostItem::new);

	DeferredItem<EgoWeaponItem> TWILIGHT = register("Twilight", "薄暝", new EgoWeaponItem.Builder("twilight_weapon", EgoWeaponSkills.TWILIGHT_ATTACK, EgoWeaponSkills.TWILIGHT_AIM)
			.level(DangerLevel.ALEPH)
			.damage(14.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(111, 111, 111, 111, 0))
			.damageTypes(new WeaponDamageTypes(
					List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL),
					WeaponDamageTypes.Selection.SIMULTANEOUS))
			.attack(new MeleeAttackDefinition(6.0))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EgoEquipmentTranslationKeys.PENDING_TWILIGHT));

	DeferredItem<EgoWeaponItem> GOLD_RUSH = register("Gold Rush", "闪金冲锋", new EgoWeaponItem.Builder("gold_rush_weapon", EgoWeaponSkills.GOLD_RUSH_ATTACK, EgoWeaponSkills.GOLD_RUSH_AIM)
			.level(DangerLevel.ALEPH)
			.damage(5.5F)
			.speed(1.5)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(2.0))
			.component(new RepeatedAttackComponent(3))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new GoldRushComponent(.1F, 240, 2400))
			.pending(EquipmentMigrationTranslationKeys.WORK_ATTRIBUTES)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> SMILE = register("Smile", "笑靥", new EgoWeaponItem.Builder("smile_weapon", EgoWeaponSkills.SMILE_ATTACK, EgoWeaponSkills.SMILE_AIM)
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
			.component(WeaponVisuals.noneVisuals())
			.component(new SmileKillComponent())
			.pending(EgoEquipmentTranslationKeys.PENDING_SMILE)
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> CENSORED = register("Censored", "CENSORED", new EgoWeaponItem.Builder("censored_weapon", EgoWeaponSkills.CENSORED_ATTACK, EgoWeaponSkills.CENSORED_AIM)
			.level(DangerLevel.ALEPH)
			.damage(9.0F)
			.speed(1.5)
			.requirements(VirtueRequirements.fromLegacy(5, 0, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.EROSION), WeaponDamageTypes.Selection.FIXED))
			.attack(new MeleeAttackDefinition(3))
			.component(new RepeatedAttackComponent(2))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new HurtRecoveryComponent(.4F))
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING));

	DeferredItem<EgoWeaponItem> SOUND_OF_A_STAR = register("Sound Of A Star", "新星之声", new EgoWeaponItem.Builder("sound_of_a_star_weapon", EgoWeaponSkills.SOUND_OF_A_STAR_ATTACK, EgoWeaponSkills.SOUND_OF_A_STAR_AIM)
			.level(DangerLevel.ALEPH)
			.damage(9.0F)
			.speed(1.67)
			.requirements(VirtueRequirements.fromLegacy(0, 5, 5, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(25.0, new ProjectileShotComponent(10, 5, true, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RationalityAttackComponent(
					List.of(new DamageRoll(8, 12), new DamageRoll(9, 11), new DamageRoll(11, 16)), .3F, .6F))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.HOSTILE))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.ACTION_TIMING)
			.pending(EquipmentMigrationTranslationKeys.STAR_TARGET_AND_THRESHOLDS));

	DeferredItem<EgoWeaponItem> PINK = register("Pink", "粉红军备", new EgoWeaponItem.Builder("pink_weapon", EgoWeaponSkills.PINK_ATTACK, EgoWeaponSkills.PINK_AIM)
			.level(DangerLevel.ALEPH)
			.damage(22.0F)
			.speed(2.0)
			.requirements(VirtueRequirements.fromLegacy(0, 5, 0, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(35.0, new ProjectileShotComponent(10, 6, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.pending(EquipmentMigrationTranslationKeys.PINK_PREPARATION));

	DeferredItem<EgoWeaponItem> ADORATION = register("Adoration", "爱慕", new EgoWeaponItem.Builder("adoration_weapon", EgoWeaponSkills.ADORATION_ATTACK, EgoWeaponSkills.ADORATION_AIM)
			.level(DangerLevel.ALEPH)
			.damage(33.0F)
			.speed(3.47)
			.requirements(VirtueRequirements.fromLegacy(0, 0, 5, 0, 5))
			.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
			.attack(new RangedAttackDefinition(15.0, new ProjectileShotComponent(10, 4, false, 1F, false),
					RangedAttackDefinition.HandPolicy.MAIN_HAND, false, SHOT))
			.component(new RepeatedAttackComponent(1))
			.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
			.component(WeaponVisuals.noneVisuals())
			.component(new DamageOverTimeComponent(Lobecorp.id("equipment/adoration"), LcDamageType.EROSION, 2, 20, 100))
			.component(new SlowOnHitComponent(100)));

	private static DeferredItem<EgoWeaponItem> register(String english, String chinese, EgoWeaponItem.Builder builder) {
		return registerAmbidextrous(english, chinese, builder.component(ItemHandType.SINGLE_HAND));
	}

	private static DeferredItem<EgoWeaponItem> registerAmbidextrous(String english, String chinese, EgoWeaponItem.Builder builder) {
		return LcItems.register(REGISTER, builder.id(), english, chinese, builder.factory());
	}

	private static DeferredItem<EgoCrossbowItem> registerCrossbow(String english, String chinese, EgoWeaponItem.Builder builder) {
		return LcItems.register(REGISTER, builder.id(), english, chinese,
				builder.component(ItemHandType.SINGLE_HAND).crossbowFactory());
	}

	private static DeferredItem<EgoWeaponItem> register(String english, String chinese, EgoWeaponItem.Builder builder,
	                                                    BiFunction<Item.Properties, List<IWeaponComponent>, ? extends EgoWeaponItem> constructor) {
		return LcItems.register(REGISTER, builder.id(), english, chinese,
				builder.component(ItemHandType.SINGLE_HAND).factory(constructor));
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
