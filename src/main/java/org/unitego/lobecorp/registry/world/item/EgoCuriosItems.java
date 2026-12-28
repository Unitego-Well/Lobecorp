package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.egocurios.EgoCurios;
import org.unitego.egocurios.GiftItems;
import org.unitego.egocurios.GiftItems.Gift;
import org.unitego.lobecorp.registry.translation.CurioPendingTranslationKeys;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.item.component.curio.*;
import org.unitego.lobecorp.world.item.curio.ComprehensionBackCurioItem;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;

import java.util.List;

/// 饰品模块持有物品和基础属性，整合端提供文本与设施、武器、虚拟实体组件。
public interface EgoCuriosItems {
	DeferredRegister.Items REGISTER = GiftItems.ITEMS;

	DeferredItem<Gift> SYRINX = bind("syrinx_curios", "Syrinx", "泣婴",
			List.of(new SpiritDamageReductionComponent(0.95F)),
				TranslationRegistry.register("item.ego_curios.syrinx_curios.description.0",
						"Lose 5% less Rationality when taking Spirit Damage.", "受到精神伤害时，减少5%的精神损耗。"));

	DeferredItem<Gift> LAMP = bind("lamp_curios", "Lamp", "目灯",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.lamp_curios.description.0", 1.5, 3));

	DeferredItem<Gift> HORNET = bind("hornet_curios", "Hornet", "黄蜂",
			List.of());

	DeferredItem<Gift> LAETITIA = bind("laetitia_curios", "Laetitia", "蕾蒂希娅",
			List.of());

	DeferredItem<Gift> HEAVEN = bind("heaven_curios", "Heaven", "穿刺极乐",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.heaven_curios.description.0", 1, 2));

	DeferredItem<Gift> DIFFRACTION = bind("diffraction_curios", "Diffraction", "虚无衍射体",
			List.of());

	DeferredItem<Gift> DISCORD = bind("discord_curios", "Discord", "不和",
			List.of(new NonlethalImmunityComponent(0.08F)),
				TranslationRegistry.register("item.ego_curios.discord_curios.description.0",
						"Eligible damage portions have an 8% chance to be negated if they wouldn't kill, trigger panic, or deplete Soul.",
						"不会致死、触发恐慌或耗尽灵魂的对应伤害段，有 8% 概率被免除。"));

	DeferredItem<Gift> PINK = bind("pink_curios", "Pink", "粉红军备",
			List.of(new WeaponDamageBonusComponent(EquipmentLinks.PINK.and(EquipmentLinks.PINK_SUIT), 0, 1.15F)),
				TranslationRegistry.register("item.ego_curios.pink_curios.description.0",
						"Wearing the full Pink E.G.O set increases the Pink E.G.O weapon's attack power by 15%.",
						"装备全套“粉红军备”E.G.O时，E.G.O武器“粉红军备”的攻击力将提高15%。"),
				TranslationRegistry.register("item.ego_curios.pink_curios.description.1", "Weapon and armor synergy is available.", "武器与护甲联动已接通。"));

	DeferredItem<Gift> HYPOCRISY = bind("hypocrisy_curios", "Hypocrisy", "伪善",
			List.of());

	DeferredItem<Gift> ADORATION = bind("adoration_curios", "Adoration", "爱慕",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.adoration_curios.description.0", -2.5, -5));

	DeferredItem<Gift> STANDARD_TRAINING_EGO = bind("standard_training_ego_curios", "Standard Training Ego", "教学用E.G.O",
			List.of());

	DeferredItem<Gift> PENITENCE = bind("penitence_curios", "Penitence", "忏悔",
			List.of(WorkEffectComponent.forSpecies(AbnormalityCatalogEntries.ONE_SIN, 10)),
				TranslationRegistry.register("item.ego_curios.penitence_curios.description.0",
						"Increases the work success rate with One Sin and Hundreds of Good Deeds by 10%.",
						"对异想体“一罪与百善”进行工作的成功率提高10%"));

	DeferredItem<Gift> IN_THE_NAME_OF_LOVE_AND_HATE = bind("in_the_name_of_love_and_hate_curios", "In The Name Of Love And Hate", "以爱与恨之名",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.in_the_name_of_love_and_hate_curios.description.0", 1, 2));

	DeferredItem<Gift> BEAR_PAWS = bind("bear_paws_curios", "Bear Paws", "熊熊抱",
			List.of(WorkEffectComponent.forSpecies(AbnormalityCatalogEntries.HAPPY_TEDDY_BEAR, 10)),
				CurioPendingTranslationKeys.BEAR_PAWS_WORK);

	DeferredItem<Gift> HORN = bind("horn_curios", "Horn", "犄角",
			List.of());

	DeferredItem<Gift> CHRISTMAS = bind("christmas_curios", "Christmas", "悲惨圣诞",
			List.of());

	DeferredItem<Gift> FAINT_AROMA = bind("faint_aroma_curios", "Faint Aroma", "余香",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.faint_aroma_curios.description.0", 0, 2));

	DeferredItem<Gift> SHEEP_IS_CLOTHING = bind("sheep_is_clothing_curios", "Sheep Is Clothing", "羊皮",
			List.of(),
				TranslationRegistry.register("item.ego_curios.sheep_is_clothing_curios.description.0",
					"...That's why I was able to make it back here safely while that wolf went hungry!",
					"...这就是为什么我能在那匹狼饿着肚子的情况下安全回到这里！"));

	DeferredItem<Gift> INSPIRED_BRAVERY_BLUE = bind("inspired_bravery_blue_curios", "Inspired Bravery Blue", "内在勇气",
			List.of(),
				TranslationRegistry.register("item.ego_curios.inspired_bravery_blue_curios.description.0",
						"As courage grows, anything becomes possible!", "勇气愈发强大，一切都成为可能！"));

	DeferredItem<Gift> RECKLESS_FOOLISHNESS_BLUE = bind("reckless_foolishness_blue_curios", "Reckless Foolishness Blue", "匹夫之勇",
			List.of(),
				TranslationRegistry.register("item.ego_curios.reckless_foolishness_blue_curios.description.0",
						"A brave warrior is always ready to charge into battle!", "充满勇气的战士时刻准备着冲锋陷阵！"));

	DeferredItem<Gift> RECKLESS_FOOLISHNESS_ORANGE = bind("reckless_foolishness_orange_curios", "Reckless Foolishness Orange", "匹夫之勇",
			List.of(),
				TranslationRegistry.register("item.ego_curios.reckless_foolishness_orange_curios.description.0",
						"Too much courage can lead to a terrible mistake.", "过度的勇气可能会铸成大错。"));

	DeferredItem<Gift> RECKLESS_FOOLISHNESS_RED = bind("reckless_foolishness_red_curios", "Reckless Foolishness Red", "匹夫之勇",
			List.of(),
				TranslationRegistry.register("item.ego_curios.reckless_foolishness_red_curios.description.0",
						"Reckless bravado will cost you everything.", "匹夫之勇，终将葬送一切。"));

	DeferredItem<Gift> BLACK_SWAN = bind("black_swan_curios", "Black Swan", "黑天鹅",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.black_swan_curios.description.0", 5, 10));

	DeferredItem<Gift> ENGULFING_DREAM = bind("engulfing_dream_curios", "Engulfing Dream", "迷魂梦境",
			List.of());

	DeferredItem<Gift> CHERRY_BLOSSOMS = bind("cherry_blossoms_curios", "Cherry Blossoms", "落樱",
			List.of());

	DeferredItem<Gift> FEATHER_OF_HONOR = bind("feather_of_honor_curios", "Feather Of Honor", "荣耀之羽",
			List.of());

	DeferredItem<Gift> SO_CUTE = bind("so_cute_curios", "So Cute", "超特么可爱！！！",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.so_cute_curios.description.0", -1, -2));

	DeferredItem<Gift> BENEDICTION = bind("benediction_curios", "Benediction", "祝福",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.benediction_curios.description.0", 3, 6));

	DeferredItem<Gift> COMPREHENSION_EYE = bind("comprehension_eye_curios", "Comprehension Eye", "理解",
			List.of(new WeaponDamageBonusComponent(EquipmentLinks.COMPREHENSION_TETH,
							0, 1.05F, true),
					new WeaponDamageBonusComponent(EquipmentLinks.COMPREHENSION_HE,
							0, 1.05F, true)),
				TranslationRegistry.register("item.ego_curios.comprehension_eye_curios.description.0",
						"Hits with a main-hand Comprehension weapon deal 5% more damage.",
						"主手使用理解武器时，命中伤害提高 5%。"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.comprehension_eye_curios.description.1", 1, 2));

	DeferredItem<Gift> SOLITUDE = bind("solitude_curios", "Solitude", "孤独",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.solitude_curios.description.0", 1.5, 3));

	DeferredItem<Gift> DA_CAPO = bind("da_capo_curios", "Da Capo", "Da Capo",
			List.of(new SpiritAbsorptionComponent(EquipmentLinks.DA_CAPO_SUIT)),
				TranslationRegistry.register("item.ego_curios.da_capo_curios.description.0",
						"While wearing the Silent Orchestra's full E.G.O armor set, absorb all Spirit Damage and recover that much Rationality instead.",
						"穿戴“沉默乐团”的E.G.O全套护甲时，能够吸收精神伤害。（免疫所有精神伤害并将之转化为恢复精神值）"),
				TranslationRegistry.register("item.ego_curios.da_capo_curios.description.1", "Matching armor enables spirit absorption.", "配套护甲的精神吸收已接通。"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.da_capo_curios.description.2", 2, 4));

	DeferredItem<Gift> GRINDER_MK4 = bind("grinder_mk4_curios", "Grinder Mk4", "粉碎机Mk4",
			List.of(WorkEffectComponent.forWorkType(WorkType.INSIGHT, 3)),
				TranslationRegistry.register("item.ego_curios.grinder_mk4_curios.description.0",
						"Increases the success rate of Insight work by 3%.", "洞察工作的成功率提高3%"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.grinder_mk4_curios.description.2", 2, 4));

	DeferredItem<Gift> RED_EYES = bind("red_eyes_curios", "Red Eyes", "赤瞳",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.red_eyes_curios.description.0", 1.5, 3));

	DeferredItem<Gift> JUSTITIA = bind("justitia_curios", "Justitia", "正义裁决者",
			List.of(WorkEffectComponent.forWorkType(WorkType.REPRESSION, 6)),
				TranslationRegistry.register("item.ego_curios.justitia_curios.description.0",
						"Increases the success rate of Repression work by 6%.", "压迫工作的成功率提高6%"));

	DeferredItem<Gift> SMILE = bind("smile_curios", "Smile", "笑靥",
			List.of());

	DeferredItem<Gift> CENSORED = bind("censored_curios", "Censored", "CENSORED",
			List.of());

	DeferredItem<Gift> TODAY_IS_EXPRESSION = bind("today_is_expression_curios", "Today Is Expression", "此刻的神色",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.today_is_expression_curios.description.0", 2, 4));

	DeferredItem<Gift> SOUND_OF_A_STAR = bind("sound_of_a_star_curios", "Sound Of A Star", "新星之声",
			List.of());

	DeferredItem<Gift> TOUGH = bind("tough_curios", "Tough", "谢顶之灾",
			List.of());

	DeferredItem<Gift> COBALT_SCAR = bind("cobalt_scar_curios", "Cobalt Scar", "郁蓝创痕",
			List.of());

	DeferredItem<Gift> MIMICRY = bind("mimicry_curios", "Mimicry", "拟态",
			List.of(new HealingBonusComponent(1.05F)),
				TranslationRegistry.register("item.ego_curios.mimicry_curios.description.0",
						"Increases healing received by 5%.", "生命值治疗效果提高5%"));

	DeferredItem<Gift> HARMONY = bind("harmony_curios", "Harmony", "谐奏放射器",
			List.of(new SpiritLossRefundComponent(0.2F)),
				TranslationRegistry.register("item.ego_curios.harmony_curios.description.0", "Restores 20% of spirit lost from damage.", "受到精神伤害时，返还实际精神损失的20%。"),
				TranslationRegistry.register("item.ego_curios.harmony_curios.description.1",
						"After taking Spirit damage, gain 0.10 attack speed for 3 seconds.",
						"精神受创后，攻击速度提高 0.10，持续 3 秒。"));

	DeferredItem<Gift> THOSE_WHO_KNOW_THE_CRUELTY_OF_WINTER_AND_THE_AROMA_OF_ROSES = bind("those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios", "Those Who Know The Cruelty Of Winter And The Aroma Of Roses", "我深知严冬的残酷...和玫瑰的芬芳...",
			List.of(),
				TranslationRegistry.register("item.ego_curios.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.0",
						"The roses bloom... the palace of snow crumbles...", "玫瑰盛开...雪宫崩塌..."),
				TranslationRegistry.register("item.ego_curios.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.1",
						"The laughing people never remembered...", "欢笑的人们不曾记得..."),
				TranslationRegistry.register("item.ego_curios.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.2",
						"the beauty who lay sleeping there...", "在那有位沉睡的美人..."));

	DeferredItem<Gift> THE_SWORD_SHARPENED_WITH_TEARS = bind("the_sword_sharpened_with_tears_curios", "The Sword Sharpened With Tears", "盈泪之剑",
			List.of());

	DeferredItem<Gift> REGRET = bind("regret_curios", "Regret", "悔恨",
			List.of());

	DeferredItem<Gift> CRIMSON_SCAR = bind("crimson_scar_curios", "Crimson Scar", "猩红创痕",
			List.of());

	DeferredItem<Gift> FOURTH_MATCH_FLAME = bind("fourth_match_flame_curios", "Fourth Match Flame", "终末火柴之光",
			List.of());

	DeferredItem<Gift> SANGUINE_DESIRE = bind("sanguine_desire_curios", "Sanguine Desire", "血之渴望",
			List.of(WorkEffectComponent.forEquipment(EquipmentLinks.SANGUINE_DESIRE,
							-10, -10),
					new ConditionalAttributeComponent(EquipmentLinks.SANGUINE_DESIRE,
							Attributes.ATTACK_SPEED, EgoCurios.id("equipment/sanguine_speed"), 0.1)),
				TranslationRegistry.register("item.ego_curios.sanguine_desire_curios.description.0",
						"Holding the Red Shoes' E.G.O weapon reduces both work success and work speed by 10 points and raises attack speed by 10 points.",
						"持有“红舞鞋”E.G.O武器时，降低10点成功率和工作速度，提高10点攻击速度。"));

	DeferredItem<Gift> SODA = bind("soda_curios", "Soda", "美味苏打",
			List.of());

	DeferredItem<Gift> MAGIC_BULLET = bind("magic_bullet_curios", "Magic Bullet", "魔弹",
			List.of(),
				TranslationRegistry.register("item.ego_curios.magic_bullet_curios.description.0",
						"Holding the Magic Bullet E.G.O weapon increases both maximum and minimum attack power by 3 points.",
						"持有“魔弹”E.G.O武器时，提高3点最大与最小攻击力。"),
				TranslationRegistry.register("item.ego_curios.magic_bullet_curios.description.1", "Magic Bullet weapon damage increases by 3.", "魔弹武器伤害提高3点。"));

	DeferredItem<Gift> ECSTASY = bind("ecstasy_curios", "Ecstasy", "沉醉",
			List.of());

	DeferredItem<Gift> LANTERN = bind("lantern_curios", "Lantern", "诱捕幻灯",
			List.of());

	DeferredItem<Gift> OUR_GALAXY = bind("our_galaxy_curios", "Our Galaxy", "小小银河",
			List.of(new PeriodicHealingComponent()),
				TranslationRegistry.register("item.ego_curios.our_galaxy_curios.description.0",
						"Restores 1 health every 5 seconds while worn.", "连续佩戴时，每 5 秒恢复 1 点生命值。"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.our_galaxy_curios.description.1", 1.5, 3));

	DeferredItem<Gift> BEAK = bind("beak_curios", "Beak", "小喙",
			List.of());

	DeferredItem<Gift> HARVEST = bind("harvest_curios", "Harvest", "猎头长耙",
			List.of());

	DeferredItem<Gift> PLEASURE = bind("pleasure_curios", "Pleasure", "因乐癫狂",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.pleasure_curios.description.0", -3, -6));

	DeferredItem<Gift> NOISE = bind("noise_curios", "Noise", "噪音",
			List.of(new ConditionalAttributeComponent(EquipmentLinks.NOISE_SUIT,
							LcAttributes.MAX_RATIONALITY, EgoCurios.id("equipment/noise_spirit"), -10),
					new ConditionalAttributeComponent(EquipmentLinks.NOISE_SUIT,
							Attributes.ATTACK_SPEED, EgoCurios.id("equipment/noise_speed"), 0.1)),
				TranslationRegistry.register("item.ego_curios.noise_curios.description.0",
						"Wearing the full Noise E.G.O armor set lowers maximum Rationality by 10 points and raises attack speed by 10 points.",
						"穿戴“噪音”E.G.O护甲全套时，减少10点最高精神值并增加10点攻击速度。"),
				TranslationRegistry.register("item.ego_curios.noise_curios.description.1", "Matching armor enables the rationality and attack speed synergy.", "配套护甲的精神上限与攻速联动已接通。"));

	DeferredItem<Gift> LOGGING = bind("logging_curios", "Logging", "伐木者",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.logging_curios.description.0", 1, 2));

	DeferredItem<Gift> GREEN_STEM = bind("green_stem_curios", "Green Stem", "绿色枝干",
			List.of(new WeaponDamageBonusComponent(EquipmentLinks.GREEN_STEM, 5, 1)),
				TranslationRegistry.register("item.ego_curios.green_stem_curios.description.0",
						"Holding the Green Stem E.G.O weapon increases both maximum and minimum attack power by 5 points.",
						"持有“绿色枝干”E.G.O武器时，最大与最小攻击力会提高5点。"),
				TranslationRegistry.register("item.ego_curios.green_stem_curios.description.1", "Green Stem weapon damage increases by 5.", "绿色枝干武器伤害提高5点。"));

	DeferredItem<Gift> FRAGMENTS_FROM_SOMEWHERE = bind("fragments_from_somewhere_curios", "Fragments From Somewhere", "彼方的裂片",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.fragments_from_somewhere_curios.description.0", 1, 2));

	DeferredItem<Gift> MOONLIGHT = bind("moonlight_curios", "Moonlight", "月光",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.moonlight_curios.description.0", 0.5, 1));

	DeferredItem<Gift> GOLD_RUSH = bind("gold_rush_curios", "Gold Rush", "闪金冲锋",
			List.of(WorkEffectComponent.forWorkType(WorkType.INSTINCT, 6)),
				TranslationRegistry.register("item.ego_curios.gold_rush_curios.description.0",
						"Increases the success rate of Instinct work by 6%.", "本能工作的成功率提高6%"));

	DeferredItem<Gift> AMITA = bind("amita_curios", "Amita", "无量",
			List.of());

	DeferredItem<Gift> WRIST_CUTTER = bind("wrist_cutter_curios", "Wrist Cutter", "割腕者",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.wrist_cutter_curios.description.0", 1, 2));

	DeferredItem<Gift> SPORE = bind("spore_curios", "Spore", "荧光菌孢",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.spore_curios.description.0", 1, 2));

	DeferredItem<Gift> EXUVIAE = bind("exuviae_curios", "Exuviae", "脱落之皮",
			List.of());

	DeferredItem<Gift> GAZE = bind("gaze_curios", "Gaze", "凝视",
			List.of());

	DeferredItem<Gift> WINGBEAT = bind("wingbeat_curios", "Wingbeat", "翅振",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.wingbeat_curios.description.0", 1, 2));

	DeferredItem<Gift> COMPREHENSION_BACK = bind("comprehension_back_curios", "Comprehension Back", "理解",
			List.of(),
				TranslationRegistry.register("item.ego_curios.comprehension_back_curios.description.0",
						"Attacking can trigger one tentacle for 25% of attack damage as Erosion.",
						"攻击时可驱动一条触手，造成攻击属性 25% 的侵蚀伤害。"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.comprehension_back_curios.description.1", 1, 2));

	DeferredItem<Gift> SOLEMN_LAMENT = bind("solemn_lament_curios", "Solemn Lament", "圣宣",
			List.of(),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.solemn_lament_curios.description.0", 1, 2));

	DeferredItem<Gift> THROUGH_THE_DARK_TWILIGHT = bind("through_the_dark_twilight_curios", "Through The Dark Twilight", "破晓",
			List.of(),
				TranslationRegistry.register("item.ego_curios.through_the_dark_twilight_curios.description.0",
						"At last the people overcame the darkness of twilight and stood ready to face the light of dawn.",
						"人们最终战胜了黄昏的黑暗，准备面对黎明的光辉。"),
				TranslationRegistry.register("item.ego_curios.through_the_dark_twilight_curios.description.1",
						"Does birdsong still echo through that shadowy forest?", "而在那片昏暗的森林中，鸟儿的叽喳鸣唱依旧响彻着吗？"),
				CurioPendingTranslationKeys.registerWorkAttributes("item.ego_curios.through_the_dark_twilight_curios.description.2", 3.5, 7));

	DeferredItem<Gift> PARADISE_LOST = bind("paradise_lost_curios", "Paradise Lost", "失乐园",
			List.of());

	static void init() {
		GiftItems.verifyExtensions();
	}

	private static DeferredItem<Gift> bind(String name, String english, String chinese,
	                                       List<ICurioComponent> components, String... descriptions) {
		var key = "item.ego_curios." + name;
		TranslationRegistry.register(key, english, chinese);
		return GiftItems.extend(name, (properties, definition) -> name.equals("comprehension_back_curios")
				? new ComprehensionBackCurioItem(properties, definition, components)
				: new EgoCurioItem(properties, definition, components), descriptions);
	}
}
