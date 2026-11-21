package org.unitego.lobecorp.registry.world.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.ArmorVisuals;
import org.unitego.lobecorp.world.item.equipment.armor.IArmorSuit;

public interface EgoArmorItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	Suit PENITENCE_SUIT = new SuitBuilder("penitence", "Penitence", "忏悔")
			.level(DangerLevel.ZAYIN)
			.physics(0.9)
			.spirit(0.8)
			.erosion(0.9)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> PENITENCE_CHESTPLATE = PENITENCE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> PENITENCE_LEGGINGS = PENITENCE_SUIT.leggings();
	DeferredItem<EgoArmorItem> PENITENCE_BOOTS = PENITENCE_SUIT.boots();
	Suit SODA_SUIT = new SuitBuilder("soda", "Soda", "美味苏打")
			.level(DangerLevel.ZAYIN)
			.physics(0.8)
			.spirit(1.0)
			.erosion(1.0)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> SODA_CHESTPLATE = SODA_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SODA_LEGGINGS = SODA_SUIT.leggings();
	DeferredItem<EgoArmorItem> SODA_BOOTS = SODA_SUIT.boots();
	Suit WINGBEAT_SUIT = new SuitBuilder("wingbeat", "Wingbeat", "翅振")
			.level(DangerLevel.ZAYIN)
			.physics(0.8)
			.spirit(0.8)
			.erosion(1.0)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> WINGBEAT_CHESTPLATE = WINGBEAT_SUIT.chestplate();
	DeferredItem<EgoArmorItem> WINGBEAT_LEGGINGS = WINGBEAT_SUIT.leggings();
	DeferredItem<EgoArmorItem> WINGBEAT_BOOTS = WINGBEAT_SUIT.boots();
	Suit STANDARD_TRAINING_EGO_SUIT = new SuitBuilder("standard_training_ego", "Standard Training Ego", "教学用E.G.O")
			.level(DangerLevel.TETH)
			.physics(0.5)
			.spirit(1.0)
			.erosion(1.5)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> STANDARD_TRAINING_EGO_CHESTPLATE = STANDARD_TRAINING_EGO_SUIT.chestplate();
	DeferredItem<EgoArmorItem> STANDARD_TRAINING_EGO_LEGGINGS = STANDARD_TRAINING_EGO_SUIT.leggings();
	DeferredItem<EgoArmorItem> STANDARD_TRAINING_EGO_BOOTS = STANDARD_TRAINING_EGO_SUIT.boots();
	Suit FOURTH_MATCH_FLAME_SUIT = new SuitBuilder("fourth_match_flame", "Fourth Match Flame", "终末火柴之光")
			.level(DangerLevel.TETH)
			.physics(0.6)
			.spirit(1.0)
			.erosion(1.5)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> FOURTH_MATCH_FLAME_CHESTPLATE = FOURTH_MATCH_FLAME_SUIT.chestplate();
	DeferredItem<EgoArmorItem> FOURTH_MATCH_FLAME_LEGGINGS = FOURTH_MATCH_FLAME_SUIT.leggings();
	DeferredItem<EgoArmorItem> FOURTH_MATCH_FLAME_BOOTS = FOURTH_MATCH_FLAME_SUIT.boots();
	Suit IN_THE_NAME_OF_LOVE_AND_HATE_SUIT = new SuitBuilder("in_the_name_of_love_and_hate", "In The Name Of Love And Hate", "以爱与恨之名")
			.visuals(ArmorVisuals.GEO_ICON)
			.level(DangerLevel.TETH)
			.physics(0.7)
			.spirit(0.8)
			.erosion(0.4)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> IN_THE_NAME_OF_LOVE_AND_HATE_CHESTPLATE = IN_THE_NAME_OF_LOVE_AND_HATE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> IN_THE_NAME_OF_LOVE_AND_HATE_LEGGINGS = IN_THE_NAME_OF_LOVE_AND_HATE_SUIT.leggings();
	DeferredItem<EgoArmorItem> IN_THE_NAME_OF_LOVE_AND_HATE_BOOTS = IN_THE_NAME_OF_LOVE_AND_HATE_SUIT.boots();
	Suit RED_EYES_SUIT = new SuitBuilder("red_eyes", "Red Eyes", "赤瞳")
			.level(DangerLevel.TETH)
			.physics(0.8)
			.spirit(0.8)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> RED_EYES_CHESTPLATE = RED_EYES_SUIT.chestplate();
	DeferredItem<EgoArmorItem> RED_EYES_LEGGINGS = RED_EYES_SUIT.leggings();
	DeferredItem<EgoArmorItem> RED_EYES_BOOTS = RED_EYES_SUIT.boots();
	Suit HORN_SUIT = new SuitBuilder("horn", "Horn", "犄角")
			.level(DangerLevel.TETH)
			.physics(0.8)
			.spirit(0.8)
			.erosion(1.5)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> HORN_CHESTPLATE = HORN_SUIT.chestplate();
	DeferredItem<EgoArmorItem> HORN_LEGGINGS = HORN_SUIT.leggings();
	DeferredItem<EgoArmorItem> HORN_BOOTS = HORN_SUIT.boots();
	Suit SOLITUDE_SUIT = new SuitBuilder("solitude", "Solitude", "孤独")
			.level(DangerLevel.TETH)
			.physics(1.5)
			.spirit(0.8)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> SOLITUDE_CHESTPLATE = SOLITUDE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SOLITUDE_LEGGINGS = SOLITUDE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SOLITUDE_BOOTS = SOLITUDE_SUIT.boots();
	Suit SCREAMING_WEDGE_SUIT = new SuitBuilder("screaming_wedge", "Screaming Wedge", "刺耳嚎叫")
			.level(DangerLevel.TETH)
			.physics(1.2)
			.spirit(0.6)
			.erosion(1.0)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> SCREAMING_WEDGE_CHESTPLATE = SCREAMING_WEDGE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SCREAMING_WEDGE_LEGGINGS = SCREAMING_WEDGE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SCREAMING_WEDGE_BOOTS = SCREAMING_WEDGE_SUIT.boots();
	Suit NOISE_SUIT = new SuitBuilder("noise", "Noise", "噪音")
			.level(DangerLevel.TETH)
			.physics(1.2)
			.spirit(0.7)
			.erosion(0.6)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> NOISE_CHESTPLATE = NOISE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> NOISE_LEGGINGS = NOISE_SUIT.leggings();
	DeferredItem<EgoArmorItem> NOISE_BOOTS = NOISE_SUIT.boots();
	Suit WRIST_CUTTER_SUIT = new SuitBuilder("wrist_cutter", "Wrist Cutter", "割腕者")
			.level(DangerLevel.TETH)
			.physics(1.0)
			.spirit(0.6)
			.erosion(1.2)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> WRIST_CUTTER_CHESTPLATE = WRIST_CUTTER_SUIT.chestplate();
	DeferredItem<EgoArmorItem> WRIST_CUTTER_LEGGINGS = WRIST_CUTTER_SUIT.leggings();
	DeferredItem<EgoArmorItem> WRIST_CUTTER_BOOTS = WRIST_CUTTER_SUIT.boots();
	Suit FRAGMENTS_FROM_SOMEWHERE_SUIT = new SuitBuilder("fragments_from_somewhere", "Fragments From Somewhere", "彼方的裂片")
			.level(DangerLevel.TETH)
			.physics(1.0)
			.spirit(1.2)
			.erosion(0.6)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> FRAGMENTS_FROM_SOMEWHERE_CHESTPLATE = FRAGMENTS_FROM_SOMEWHERE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> FRAGMENTS_FROM_SOMEWHERE_LEGGINGS = FRAGMENTS_FROM_SOMEWHERE_SUIT.leggings();
	DeferredItem<EgoArmorItem> FRAGMENTS_FROM_SOMEWHERE_BOOTS = FRAGMENTS_FROM_SOMEWHERE_SUIT.boots();
	Suit REGRET_SUIT = new SuitBuilder("regret", "Regret", "悔恨")
			.level(DangerLevel.TETH)
			.physics(0.7)
			.spirit(1.2)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> REGRET_CHESTPLATE = REGRET_SUIT.chestplate();
	DeferredItem<EgoArmorItem> REGRET_LEGGINGS = REGRET_SUIT.leggings();
	DeferredItem<EgoArmorItem> REGRET_BOOTS = REGRET_SUIT.boots();
	Suit BEAK_SUIT = new SuitBuilder("beak", "Beak", "小喙")
			.level(DangerLevel.TETH)
			.physics(0.7)
			.spirit(0.8)
			.erosion(1.2)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> BEAK_CHESTPLATE = BEAK_SUIT.chestplate();
	DeferredItem<EgoArmorItem> BEAK_LEGGINGS = BEAK_SUIT.leggings();
	DeferredItem<EgoArmorItem> BEAK_BOOTS = BEAK_SUIT.boots();
	Suit LANTERN_SUIT = new SuitBuilder("lantern", "Lantern", "诱捕幻灯")
			.level(DangerLevel.TETH)
			.physics(0.8)
			.spirit(0.7)
			.erosion(1.2)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> LANTERN_CHESTPLATE = LANTERN_SUIT.chestplate();
	DeferredItem<EgoArmorItem> LANTERN_LEGGINGS = LANTERN_SUIT.leggings();
	DeferredItem<EgoArmorItem> LANTERN_BOOTS = LANTERN_SUIT.boots();
	Suit TODAY_IS_EXPRESSION_SUIT = new SuitBuilder("today_is_expression", "Today Is Expression", "此刻的神色")
			.level(DangerLevel.TETH)
			.physics(0.7)
			.spirit(0.6)
			.erosion(1.5)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> TODAY_IS_EXPRESSION_CHESTPLATE = TODAY_IS_EXPRESSION_SUIT.chestplate();
	DeferredItem<EgoArmorItem> TODAY_IS_EXPRESSION_LEGGINGS = TODAY_IS_EXPRESSION_SUIT.leggings();
	DeferredItem<EgoArmorItem> TODAY_IS_EXPRESSION_BOOTS = TODAY_IS_EXPRESSION_SUIT.boots();
	Suit SO_CUTE_SUIT = new SuitBuilder("so_cute", "So Cute", "超特么可爱！！！")
			.level(DangerLevel.TETH)
			.physics(0.8)
			.spirit(1.5)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> SO_CUTE_CHESTPLATE = SO_CUTE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SO_CUTE_LEGGINGS = SO_CUTE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SO_CUTE_BOOTS = SO_CUTE_SUIT.boots();
	Suit LIFE_FOR_A_DAREDEVIL_SUIT = new SuitBuilder("life_for_a_daredevil", "Life For A Daredevil", "决死之心")
			.level(DangerLevel.TETH)
			.physics(0.6)
			.spirit(0.9)
			.erosion(0.9)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> LIFE_FOR_A_DAREDEVIL_CHESTPLATE = LIFE_FOR_A_DAREDEVIL_SUIT.chestplate();
	DeferredItem<EgoArmorItem> LIFE_FOR_A_DAREDEVIL_LEGGINGS = LIFE_FOR_A_DAREDEVIL_SUIT.leggings();
	DeferredItem<EgoArmorItem> LIFE_FOR_A_DAREDEVIL_BOOTS = LIFE_FOR_A_DAREDEVIL_SUIT.boots();
	Suit ENGULFING_DREAM_SUIT = new SuitBuilder("engulfing_dream", "Engulfing Dream", "迷魂梦境")
			.level(DangerLevel.TETH)
			.physics(1.2)
			.spirit(0.8)
			.erosion(0.7)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> ENGULFING_DREAM_CHESTPLATE = ENGULFING_DREAM_SUIT.chestplate();
	DeferredItem<EgoArmorItem> ENGULFING_DREAM_LEGGINGS = ENGULFING_DREAM_SUIT.leggings();
	DeferredItem<EgoArmorItem> ENGULFING_DREAM_BOOTS = ENGULFING_DREAM_SUIT.boots();
	Suit CHERRY_BLOSSOMS_SUIT = new SuitBuilder("cherry_blossoms", "Cherry Blossoms", "落樱")
			.level(DangerLevel.TETH)
			.physics(1.2)
			.spirit(0.6)
			.erosion(0.7)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> CHERRY_BLOSSOMS_CHESTPLATE = CHERRY_BLOSSOMS_SUIT.chestplate();
	DeferredItem<EgoArmorItem> CHERRY_BLOSSOMS_LEGGINGS = CHERRY_BLOSSOMS_SUIT.leggings();
	DeferredItem<EgoArmorItem> CHERRY_BLOSSOMS_BOOTS = CHERRY_BLOSSOMS_SUIT.boots();
	Suit TOUGH_SUIT = new SuitBuilder("tough", "Tough", "谢顶之灾")
			.level(DangerLevel.TETH)
			.physics(1.0)
			.spirit(1.0)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> TOUGH_CHESTPLATE = TOUGH_SUIT.chestplate();
	DeferredItem<EgoArmorItem> TOUGH_LEGGINGS = TOUGH_SUIT.leggings();
	DeferredItem<EgoArmorItem> TOUGH_BOOTS = TOUGH_SUIT.boots();
	Suit BEAR_PAWS_SUIT = new SuitBuilder("bear_paws", "Bear Paws", "熊熊抱")
			.level(DangerLevel.HE)
			.physics(0.8)
			.spirit(1.0)
			.erosion(1.0)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> BEAR_PAWS_CHESTPLATE = BEAR_PAWS_SUIT.chestplate();
	DeferredItem<EgoArmorItem> BEAR_PAWS_LEGGINGS = BEAR_PAWS_SUIT.leggings();
	DeferredItem<EgoArmorItem> BEAR_PAWS_BOOTS = BEAR_PAWS_SUIT.boots();
	Suit SANGUINE_DESIRE_SUIT = new SuitBuilder("sanguine_desire", "Sanguine Desire", "血之渴望")
			.level(DangerLevel.HE)
			.physics(0.5)
			.spirit(1.2)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> SANGUINE_DESIRE_CHESTPLATE = SANGUINE_DESIRE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SANGUINE_DESIRE_LEGGINGS = SANGUINE_DESIRE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SANGUINE_DESIRE_BOOTS = SANGUINE_DESIRE_SUIT.boots();
	Suit SYRINX_SUIT = new SuitBuilder("syrinx", "Syrinx", "泣婴")
			.level(DangerLevel.HE)
			.physics(1.2)
			.spirit(0.5)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> SYRINX_CHESTPLATE = SYRINX_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SYRINX_LEGGINGS = SYRINX_SUIT.leggings();
	DeferredItem<EgoArmorItem> SYRINX_BOOTS = SYRINX_SUIT.boots();
	Suit DA_CAPO_SUIT = new SuitBuilder("da_capo", "Da Capo", "Da Capo")
			.level(DangerLevel.HE)
			.physics(0.5)
			.spirit(0.2)
			.erosion(0.5)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> DA_CAPO_CHESTPLATE = DA_CAPO_SUIT.chestplate();
	DeferredItem<EgoArmorItem> DA_CAPO_LEGGINGS = DA_CAPO_SUIT.leggings();
	DeferredItem<EgoArmorItem> DA_CAPO_BOOTS = DA_CAPO_SUIT.boots();
	Suit LOGGING_SUIT = new SuitBuilder("logging", "Logging", "伐木者")
			.level(DangerLevel.HE)
			.physics(0.8)
			.spirit(1.2)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> LOGGING_CHESTPLATE = LOGGING_SUIT.chestplate();
	DeferredItem<EgoArmorItem> LOGGING_LEGGINGS = LOGGING_SUIT.leggings();
	DeferredItem<EgoArmorItem> LOGGING_BOOTS = LOGGING_SUIT.boots();
	Suit FROST_SPLINTER_SUIT = new SuitBuilder("frost_splinter", "Frost Splinter", "霜之碎片")
			.level(DangerLevel.HE)
			.physics(1.3)
			.spirit(0.6)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> FROST_SPLINTER_CHESTPLATE = FROST_SPLINTER_SUIT.chestplate();
	DeferredItem<EgoArmorItem> FROST_SPLINTER_LEGGINGS = FROST_SPLINTER_SUIT.leggings();
	DeferredItem<EgoArmorItem> FROST_SPLINTER_BOOTS = FROST_SPLINTER_SUIT.boots();
	Suit GRINDER_MK4_SUIT = new SuitBuilder("grinder_mk4", "Grinder Mk4", "粉碎机Mk4")
			.level(DangerLevel.HE)
			.physics(0.6)
			.spirit(1.3)
			.erosion(0.9)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> GRINDER_MK4_CHESTPLATE = GRINDER_MK4_SUIT.chestplate();
	DeferredItem<EgoArmorItem> GRINDER_MK4_LEGGINGS = GRINDER_MK4_SUIT.leggings();
	DeferredItem<EgoArmorItem> GRINDER_MK4_BOOTS = GRINDER_MK4_SUIT.boots();
	Suit CHRISTMAS_SUIT = new SuitBuilder("christmas", "Christmas", "悲惨圣诞")
			.level(DangerLevel.HE)
			.physics(0.8)
			.spirit(0.6)
			.erosion(1.3)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> CHRISTMAS_CHESTPLATE = CHRISTMAS_SUIT.chestplate();
	DeferredItem<EgoArmorItem> CHRISTMAS_LEGGINGS = CHRISTMAS_SUIT.leggings();
	DeferredItem<EgoArmorItem> CHRISTMAS_BOOTS = CHRISTMAS_SUIT.boots();
	Suit HORNET_SUIT = new SuitBuilder("hornet", "Hornet", "黄蜂")
			.level(DangerLevel.HE)
			.physics(0.7)
			.spirit(0.7)
			.erosion(0.7)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> HORNET_CHESTPLATE = HORNET_SUIT.chestplate();
	DeferredItem<EgoArmorItem> HORNET_LEGGINGS = HORNET_SUIT.leggings();
	DeferredItem<EgoArmorItem> HORNET_BOOTS = HORNET_SUIT.boots();
	Suit OUR_GALAXY_SUIT = new SuitBuilder("our_galaxy", "Our Galaxy", "小小银河")
			.level(DangerLevel.HE)
			.physics(0.8)
			.spirit(0.8)
			.erosion(1.2)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> OUR_GALAXY_CHESTPLATE = OUR_GALAXY_SUIT.chestplate();
	DeferredItem<EgoArmorItem> OUR_GALAXY_LEGGINGS = OUR_GALAXY_SUIT.leggings();
	DeferredItem<EgoArmorItem> OUR_GALAXY_BOOTS = OUR_GALAXY_SUIT.boots();
	Suit LAETITIA_SUIT = new SuitBuilder("laetitia", "Laetitia", "蕾蒂希娅")
			.level(DangerLevel.HE)
			.physics(0.7)
			.spirit(0.7)
			.erosion(0.7)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> LAETITIA_CHESTPLATE = LAETITIA_SUIT.chestplate();
	DeferredItem<EgoArmorItem> LAETITIA_LEGGINGS = LAETITIA_SUIT.leggings();
	DeferredItem<EgoArmorItem> LAETITIA_BOOTS = LAETITIA_SUIT.boots();
	Suit SOLEMN_LAMENT_SUIT = new SuitBuilder("solemn_lament", "Solemn Lament", "圣宣")
			.level(DangerLevel.HE)
			.physics(1.2)
			.spirit(0.8)
			.erosion(0.5)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> SOLEMN_LAMENT_CHESTPLATE = SOLEMN_LAMENT_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SOLEMN_LAMENT_LEGGINGS = SOLEMN_LAMENT_SUIT.leggings();
	DeferredItem<EgoArmorItem> SOLEMN_LAMENT_BOOTS = SOLEMN_LAMENT_SUIT.boots();
	Suit MAGIC_BULLET_SUIT = new SuitBuilder("magic_bullet", "Magic Bullet", "魔弹")
			.visuals(ArmorVisuals.GEO_ICON)
			.level(DangerLevel.HE)
			.physics(0.7)
			.spirit(0.7)
			.erosion(0.7)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> MAGIC_BULLET_CHESTPLATE = MAGIC_BULLET_SUIT.chestplate();
	DeferredItem<EgoArmorItem> MAGIC_BULLET_LEGGINGS = MAGIC_BULLET_SUIT.leggings();
	DeferredItem<EgoArmorItem> MAGIC_BULLET_BOOTS = MAGIC_BULLET_SUIT.boots();
	Suit BLACK_SWAN_SUIT = new SuitBuilder("black_swan", "Black Swan", "黑天鹅")
			.level(DangerLevel.HE)
			.physics(0.6)
			.spirit(1.2)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> BLACK_SWAN_CHESTPLATE = BLACK_SWAN_SUIT.chestplate();
	DeferredItem<EgoArmorItem> BLACK_SWAN_LEGGINGS = BLACK_SWAN_SUIT.leggings();
	DeferredItem<EgoArmorItem> BLACK_SWAN_BOOTS = BLACK_SWAN_SUIT.boots();
	Suit PLEASURE_SUIT = new SuitBuilder("pleasure", "Pleasure", "因乐癫狂")
			.level(DangerLevel.HE)
			.physics(1.2)
			.spirit(0.8)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> PLEASURE_CHESTPLATE = PLEASURE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> PLEASURE_LEGGINGS = PLEASURE_SUIT.leggings();
	DeferredItem<EgoArmorItem> PLEASURE_BOOTS = PLEASURE_SUIT.boots();
	Suit GAZE_SUIT = new SuitBuilder("gaze", "Gaze", "凝视")
			.level(DangerLevel.HE)
			.physics(1.0)
			.spirit(0.8)
			.erosion(1.0)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> GAZE_CHESTPLATE = GAZE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> GAZE_LEGGINGS = GAZE_SUIT.leggings();
	DeferredItem<EgoArmorItem> GAZE_BOOTS = GAZE_SUIT.boots();
	Suit HARVEST_SUIT = new SuitBuilder("harvest", "Harvest", "猎头长耙")
			.level(DangerLevel.HE)
			.physics(0.6)
			.spirit(0.8)
			.erosion(1.3)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> HARVEST_CHESTPLATE = HARVEST_SUIT.chestplate();
	DeferredItem<EgoArmorItem> HARVEST_LEGGINGS = HARVEST_SUIT.leggings();
	DeferredItem<EgoArmorItem> HARVEST_BOOTS = HARVEST_SUIT.boots();
	Suit LAMP_SUIT = new SuitBuilder("lamp", "Lamp", "目灯")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(0.7)
			.erosion(0.4)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> LAMP_CHESTPLATE = LAMP_SUIT.chestplate();
	DeferredItem<EgoArmorItem> LAMP_LEGGINGS = LAMP_SUIT.leggings();
	DeferredItem<EgoArmorItem> LAMP_BOOTS = LAMP_SUIT.boots();
	Suit GREEN_STEM_SUIT = new SuitBuilder("green_stem", "Green Stem", "绿色枝干")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(1.2)
			.erosion(0.6)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> GREEN_STEM_CHESTPLATE = GREEN_STEM_SUIT.chestplate();
	DeferredItem<EgoArmorItem> GREEN_STEM_LEGGINGS = GREEN_STEM_SUIT.leggings();
	DeferredItem<EgoArmorItem> GREEN_STEM_BOOTS = GREEN_STEM_SUIT.boots();
	Suit CRIMSON_SCAR_SUIT = new SuitBuilder("crimson_scar", "Crimson Scar", "猩红创痕")
			.level(DangerLevel.WAW)
			.physics(0.6)
			.spirit(0.6)
			.erosion(0.6)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> CRIMSON_SCAR_CHESTPLATE = CRIMSON_SCAR_SUIT.chestplate();
	DeferredItem<EgoArmorItem> CRIMSON_SCAR_LEGGINGS = CRIMSON_SCAR_SUIT.leggings();
	DeferredItem<EgoArmorItem> CRIMSON_SCAR_BOOTS = CRIMSON_SCAR_SUIT.boots();
	Suit COBALT_SCAR_SUIT = new SuitBuilder("cobalt_scar", "Cobalt Scar", "郁蓝创痕")
			.level(DangerLevel.WAW)
			.physics(0.4)
			.spirit(0.8)
			.erosion(0.7)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> COBALT_SCAR_CHESTPLATE = COBALT_SCAR_SUIT.chestplate();
	DeferredItem<EgoArmorItem> COBALT_SCAR_LEGGINGS = COBALT_SCAR_SUIT.leggings();
	DeferredItem<EgoArmorItem> COBALT_SCAR_BOOTS = COBALT_SCAR_SUIT.boots();
	Suit FAINT_AROMA_SUIT = new SuitBuilder("faint_aroma", "Faint Aroma", "余香")
			.level(DangerLevel.WAW)
			.physics(1.2)
			.spirit(0.6)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> FAINT_AROMA_CHESTPLATE = FAINT_AROMA_SUIT.chestplate();
	DeferredItem<EgoArmorItem> FAINT_AROMA_LEGGINGS = FAINT_AROMA_SUIT.leggings();
	DeferredItem<EgoArmorItem> FAINT_AROMA_BOOTS = FAINT_AROMA_SUIT.boots();
	Suit GOLD_RUSH_SUIT = new SuitBuilder("gold_rush", "Gold Rush", "闪金冲锋")
			.level(DangerLevel.WAW)
			.physics(0.4)
			.spirit(0.7)
			.erosion(0.8)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> GOLD_RUSH_CHESTPLATE = GOLD_RUSH_SUIT.chestplate();
	DeferredItem<EgoArmorItem> GOLD_RUSH_LEGGINGS = GOLD_RUSH_SUIT.leggings();
	DeferredItem<EgoArmorItem> GOLD_RUSH_BOOTS = GOLD_RUSH_SUIT.boots();
	Suit SPORE_SUIT = new SuitBuilder("spore", "Spore", "荧光菌孢")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(0.6)
			.erosion(1.2)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> SPORE_CHESTPLATE = SPORE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SPORE_LEGGINGS = SPORE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SPORE_BOOTS = SPORE_SUIT.boots();
	Suit ECSTASY_SUIT = new SuitBuilder("ecstasy", "Ecstasy", "沉醉")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(0.8)
			.erosion(0.8)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> ECSTASY_CHESTPLATE = ECSTASY_SUIT.chestplate();
	DeferredItem<EgoArmorItem> ECSTASY_LEGGINGS = ECSTASY_SUIT.leggings();
	DeferredItem<EgoArmorItem> ECSTASY_BOOTS = ECSTASY_SUIT.boots();
	Suit HEAVEN_SUIT = new SuitBuilder("heaven", "Heaven", "穿刺极乐")
			.level(DangerLevel.WAW)
			.physics(1.2)
			.spirit(0.8)
			.erosion(0.6)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> HEAVEN_CHESTPLATE = HEAVEN_SUIT.chestplate();
	DeferredItem<EgoArmorItem> HEAVEN_LEGGINGS = HEAVEN_SUIT.leggings();
	DeferredItem<EgoArmorItem> HEAVEN_BOOTS = HEAVEN_SUIT.boots();
	Suit THE_SWORD_SHARPENED_WITH_TEARS_SUIT = new SuitBuilder("the_sword_sharpened_with_tears", "The Sword Sharpened With Tears", "盈泪之剑")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(0.8)
			.erosion(0.8)
			.soul(0.8)
			.register();
	DeferredItem<EgoArmorItem> THE_SWORD_SHARPENED_WITH_TEARS_CHESTPLATE = THE_SWORD_SHARPENED_WITH_TEARS_SUIT.chestplate();
	DeferredItem<EgoArmorItem> THE_SWORD_SHARPENED_WITH_TEARS_LEGGINGS = THE_SWORD_SHARPENED_WITH_TEARS_SUIT.leggings();
	DeferredItem<EgoArmorItem> THE_SWORD_SHARPENED_WITH_TEARS_BOOTS = THE_SWORD_SHARPENED_WITH_TEARS_SUIT.boots();
	Suit EXUVIAE_SUIT = new SuitBuilder("exuviae", "Exuviae", "脱落之皮")
			.level(DangerLevel.WAW)
			.physics(0.6)
			.spirit(0.8)
			.erosion(1.2)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> EXUVIAE_CHESTPLATE = EXUVIAE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> EXUVIAE_LEGGINGS = EXUVIAE_SUIT.leggings();
	DeferredItem<EgoArmorItem> EXUVIAE_BOOTS = EXUVIAE_SUIT.boots();
	Suit FEATHER_OF_HONOR_SUIT = new SuitBuilder("feather_of_honor", "Feather Of Honor", "荣耀之羽")
			.level(DangerLevel.WAW)
			.physics(0.6)
			.spirit(0.6)
			.erosion(1.3)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> FEATHER_OF_HONOR_CHESTPLATE = FEATHER_OF_HONOR_SUIT.chestplate();
	DeferredItem<EgoArmorItem> FEATHER_OF_HONOR_LEGGINGS = FEATHER_OF_HONOR_SUIT.leggings();
	DeferredItem<EgoArmorItem> FEATHER_OF_HONOR_BOOTS = FEATHER_OF_HONOR_SUIT.boots();
	Suit DISCORD_SUIT = new SuitBuilder("discord", "Discord", "不和")
			.level(DangerLevel.WAW)
			.physics(1.2)
			.spirit(0.8)
			.erosion(0.6)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> DISCORD_CHESTPLATE = DISCORD_SUIT.chestplate();
	DeferredItem<EgoArmorItem> DISCORD_LEGGINGS = DISCORD_SUIT.leggings();
	DeferredItem<EgoArmorItem> DISCORD_BOOTS = DISCORD_SUIT.boots();
	Suit MOONLIGHT_SUIT = new SuitBuilder("moonlight", "Moonlight", "月光")
			.level(DangerLevel.WAW)
			.physics(0.8)
			.spirit(0.4)
			.erosion(0.7)
			.soul(2.0)
			.register();
	DeferredItem<EgoArmorItem> MOONLIGHT_CHESTPLATE = MOONLIGHT_SUIT.chestplate();
	DeferredItem<EgoArmorItem> MOONLIGHT_LEGGINGS = MOONLIGHT_SUIT.leggings();
	DeferredItem<EgoArmorItem> MOONLIGHT_BOOTS = MOONLIGHT_SUIT.boots();
	Suit HYPOCRISY_SUIT = new SuitBuilder("hypocrisy", "Hypocrisy", "伪善")
			.level(DangerLevel.WAW)
			.physics(0.7)
			.spirit(0.5)
			.erosion(1.3)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> HYPOCRISY_CHESTPLATE = HYPOCRISY_SUIT.chestplate();
	DeferredItem<EgoArmorItem> HYPOCRISY_LEGGINGS = HYPOCRISY_SUIT.leggings();
	DeferredItem<EgoArmorItem> HYPOCRISY_BOOTS = HYPOCRISY_SUIT.boots();
	Suit AMITA_SUIT = new SuitBuilder("amita", "Amita", "无量")
			.level(DangerLevel.WAW)
			.physics(0.5)
			.spirit(1.3)
			.erosion(0.7)
			.soul(1.5)
			.register();
	DeferredItem<EgoArmorItem> AMITA_CHESTPLATE = AMITA_SUIT.chestplate();
	DeferredItem<EgoArmorItem> AMITA_LEGGINGS = AMITA_SUIT.leggings();
	DeferredItem<EgoArmorItem> AMITA_BOOTS = AMITA_SUIT.boots();
	Suit MIMICRY_SUIT = new SuitBuilder("mimicry", "Mimicry", "拟态")
			.level(DangerLevel.ALEPH)
			.physics(0.2)
			.spirit(0.5)
			.erosion(0.5)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> MIMICRY_CHESTPLATE = MIMICRY_SUIT.chestplate();
	DeferredItem<EgoArmorItem> MIMICRY_LEGGINGS = MIMICRY_SUIT.leggings();
	DeferredItem<EgoArmorItem> MIMICRY_BOOTS = MIMICRY_SUIT.boots();
	Suit PARADISE_LOST_SUIT = new SuitBuilder("paradise_lost", "Paradise Lost", "失乐园")
			.level(DangerLevel.ALEPH)
			.physics(0.5)
			.spirit(0.5)
			.erosion(0.5)
			.soul(0.3)
			.register();
	DeferredItem<EgoArmorItem> PARADISE_LOST_CHESTPLATE = PARADISE_LOST_SUIT.chestplate();
	DeferredItem<EgoArmorItem> PARADISE_LOST_LEGGINGS = PARADISE_LOST_SUIT.leggings();
	DeferredItem<EgoArmorItem> PARADISE_LOST_BOOTS = PARADISE_LOST_SUIT.boots();
	Suit JUSTITIA_SUIT = new SuitBuilder("justitia", "Justitia", "正义裁决者")
			.level(DangerLevel.ALEPH)
			.physics(0.5)
			.spirit(0.5)
			.erosion(0.5)
			.soul(0.5)
			.register();
	DeferredItem<EgoArmorItem> JUSTITIA_CHESTPLATE = JUSTITIA_SUIT.chestplate();
	DeferredItem<EgoArmorItem> JUSTITIA_LEGGINGS = JUSTITIA_SUIT.leggings();
	DeferredItem<EgoArmorItem> JUSTITIA_BOOTS = JUSTITIA_SUIT.boots();
	Suit TWILIGHT_SUIT = new SuitBuilder("twilight", "Twilight", "薄暝")
			.level(DangerLevel.ALEPH)
			.physics(0.3)
			.spirit(0.3)
			.erosion(0.3)
			.soul(0.5)
			.register();
	DeferredItem<EgoArmorItem> TWILIGHT_CHESTPLATE = TWILIGHT_SUIT.chestplate();
	DeferredItem<EgoArmorItem> TWILIGHT_LEGGINGS = TWILIGHT_SUIT.leggings();
	DeferredItem<EgoArmorItem> TWILIGHT_BOOTS = TWILIGHT_SUIT.boots();
	Suit SMILE_SUIT = new SuitBuilder("smile", "Smile", "笑靥")
			.level(DangerLevel.ALEPH)
			.physics(0.5)
			.spirit(0.5)
			.erosion(0.2)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> SMILE_CHESTPLATE = SMILE_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SMILE_LEGGINGS = SMILE_SUIT.leggings();
	DeferredItem<EgoArmorItem> SMILE_BOOTS = SMILE_SUIT.boots();
	Suit SOUND_OF_A_STAR_SUIT = new SuitBuilder("sound_of_a_star", "Sound Of A Star", "新星之声")
			.level(DangerLevel.ALEPH)
			.physics(0.4)
			.spirit(0.4)
			.erosion(0.4)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> SOUND_OF_A_STAR_CHESTPLATE = SOUND_OF_A_STAR_SUIT.chestplate();
	DeferredItem<EgoArmorItem> SOUND_OF_A_STAR_LEGGINGS = SOUND_OF_A_STAR_SUIT.leggings();
	DeferredItem<EgoArmorItem> SOUND_OF_A_STAR_BOOTS = SOUND_OF_A_STAR_SUIT.boots();
	Suit ADORATION_SUIT = new SuitBuilder("adoration", "Adoration", "爱慕")
			.level(DangerLevel.ALEPH)
			.physics(0.3)
			.spirit(0.6)
			.erosion(0.3)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> ADORATION_CHESTPLATE = ADORATION_SUIT.chestplate();
	DeferredItem<EgoArmorItem> ADORATION_LEGGINGS = ADORATION_SUIT.leggings();
	DeferredItem<EgoArmorItem> ADORATION_BOOTS = ADORATION_SUIT.boots();
	Suit PINK_SUIT = new SuitBuilder("pink", "Pink", "粉红军备")
			.level(DangerLevel.ALEPH)
			.physics(0.5)
			.spirit(0.3)
			.erosion(0.4)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> PINK_CHESTPLATE = PINK_SUIT.chestplate();
	DeferredItem<EgoArmorItem> PINK_LEGGINGS = PINK_SUIT.leggings();
	DeferredItem<EgoArmorItem> PINK_BOOTS = PINK_SUIT.boots();

	private static Suit registerSuit(String id, String english, String chinese, DangerLevel level, Resistance resistance, ArmorVisuals visuals) {
		return new Suit(registerPiece(id, english, chinese, level, resistance, visuals, ArmorType.CHESTPLATE, "chestplate", "Chestplate", "胸甲"),
				registerPiece(id, english, chinese, level, resistance, visuals, ArmorType.LEGGINGS, "leggings", "Leggings", "护腿"),
				registerPiece(id, english, chinese, level, resistance, visuals, ArmorType.BOOTS, "boots", "Boots", "靴子"));
	}

	private static DeferredItem<EgoArmorItem> registerPiece(String id, String english, String chinese, DangerLevel level,
	                                                        Resistance resistance, ArmorVisuals visuals, ArmorType type, String suffix, String enSuffix, String cnSuffix) {
		var attributes = resistance.attributes(level, type);
		var equippable = Equippable.builder(type.getSlot())
				.setEquipSound(SoundEvents.ARMOR_EQUIP_IRON);
		if (visuals.geo()) {
			equippable.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Lobecorp.id("ego/" + id)));
		}
		var equipment = equippable.build();
		return LcItems.register(REGISTER, id + "_" + suffix, english + " " + enSuffix, chinese + "·" + cnSuffix,
				properties -> new EgoArmorItem(DangerLevelUtil.withLevel(properties, level)
						.stacksTo(1)
						.fireResistant()
						.enchantable(9)
						.setNoCombineRepair()
						.component(LcDataComponents.VIRTUE_REQUIREMENTS.get(), VirtueRequirements.NONE)
						.component(DataComponents.EQUIPPABLE, equipment)
						.attributes(attributes), id, type, visuals));
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	record Suit(DeferredItem<EgoArmorItem> chestplate, DeferredItem<EgoArmorItem> leggings,
	                   DeferredItem<EgoArmorItem> boots) implements IArmorSuit {
		@Override
		public boolean matches(LivingEntity entity) {
			return entity.getItemBySlot(EquipmentSlot.CHEST).is(chestplate.get())
					&& entity.getItemBySlot(EquipmentSlot.LEGS).is(leggings.get())
					&& entity.getItemBySlot(EquipmentSlot.FEET).is(boots.get());
		}
	}

	record Resistance(double physics, double spirit, double erosion, double soul) {
		public ItemAttributeModifiers attributes(DangerLevel level, ArmorType type) {
			var material = MaterialValues.forLevel(level);
			var builder = ItemAttributeModifiers.builder();
			var slot = EquipmentSlotGroup.bySlot(type.getSlot());
			var modifierId = Lobecorp.id("ego_armor/" + type.getName());
			double offset = switch (type) {
				case CHESTPLATE -> 0.01;
				case LEGGINGS -> 0;
				case BOOTS -> -0.01;
				default -> throw new IllegalArgumentException("不支持的 E.G.O 护甲栏位：" + type);
			};
			builder.add(Attributes.ARMOR, new AttributeModifier(modifierId, material.defense(type), AttributeModifier.Operation.ADD_VALUE), slot);
			builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, material.toughness(), AttributeModifier.Operation.ADD_VALUE), slot);
			builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(modifierId, material.knockback(), AttributeModifier.Operation.ADD_VALUE), slot);
			addResistance(builder, LcAttributes.PHYSICS_VULNERABLE, physics, 1, offset, type, slot);
			addResistance(builder, LcAttributes.SPIRIT_VULNERABLE, spirit, 1, offset, type, slot);
			addResistance(builder, LcAttributes.EROSION_VULNERABLE, erosion, 1.5, offset, type, slot);
			addResistance(builder, LcAttributes.THE_SOUL_VULNERABLE, soul, 2, offset, type, slot);
			return builder.build();
		}

		private static void addResistance(ItemAttributeModifiers.Builder builder, Holder<Attribute> attribute,
		                                  double resistance, double baseline, double offset,
		                                  ArmorType type, EquipmentSlotGroup slot) {
			// 三件均分相对基线的差值；靴减0.01、胸加0.01，完整套装仍为声明抗性。
			builder.add(attribute, new AttributeModifier(Lobecorp.id("ego_armor/" + type.getName()),
					(resistance - baseline) / 3 + offset, AttributeModifier.Operation.ADD_VALUE), slot);
		}
	}

	record MaterialValues(int boots, int leggings, int chestplate, double toughness, double knockback) {
		public static MaterialValues forLevel(DangerLevel level) {
			return switch (level) {
				case ZAYIN -> new MaterialValues(1, 2, 3, 0.5, 0);
				case TETH -> new MaterialValues(2, 5, 6, 1, 0);
				case HE -> new MaterialValues(3, 6, 8, 2, 0.025);
				case WAW -> new MaterialValues(4, 7, 9, 3, 0.05);
				case ALEPH -> new MaterialValues(4, 8, 10, 4, 0.1);
			};
		}

		public int defense(ArmorType type) {
			return switch (type) {
				case BOOTS -> boots;
				case LEGGINGS -> leggings;
				case CHESTPLATE -> chestplate;
				default -> throw new IllegalArgumentException("不支持的 E.G.O 护甲栏位：" + type);
			};
		}
	}

	class SuitBuilder {
		private final String id;
		private final String english;
		private final String chinese;
		private DangerLevel level;
		private ArmorVisuals visuals = ArmorVisuals.NONE;
		private double physics = Double.NaN;
		private double spirit = Double.NaN;
		private double erosion = Double.NaN;
		private double soul = Double.NaN;

		public SuitBuilder(String id, String english, String chinese) {
			this.id = id;
			this.english = english;
			this.chinese = chinese;
		}

		public SuitBuilder level(DangerLevel value) {
			level = value;
			return this;
		}

		public SuitBuilder visuals(ArmorVisuals value) {
			visuals = value;
			return this;
		}

		public SuitBuilder physics(double value) {
			physics = value;
			return this;
		}

		public SuitBuilder spirit(double value) {
			spirit = value;
			return this;
		}

		public SuitBuilder erosion(double value) {
			erosion = value;
			return this;
		}

		public SuitBuilder soul(double value) {
			soul = value;
			return this;
		}

		public Suit register() {
			if (level == null || Double.isNaN(physics) || Double.isNaN(spirit) || Double.isNaN(erosion) || Double.isNaN(soul)) {
				throw new IllegalStateException("E.G.O suit " + id + " must declare level and all four resistances");
			}
			return registerSuit(id, english, chinese, level, new Resistance(physics, spirit, erosion, soul), visuals);
		}
	}
}
