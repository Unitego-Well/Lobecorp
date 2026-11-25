package org.unitego.lobecorp.registry.world.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.CurioPendingTranslationKeys;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.item.component.curio.*;
import org.unitego.lobecorp.world.item.curio.ComprehensionBackCurioItem;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.CurioAttributeModifiers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

public interface EgoCuriosItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);

	DeferredItem<EgoCurioItem> SYRINX = LcItems.register(REGISTER, "syrinx_curios", "Syrinx", "泣婴",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(-2)
					.prudence(-2)
					.justice(6, 6, 6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.syrinx_curios.description.0",
								"Lose 5% less Rationality when taking Spirit Damage.", "受到精神伤害时，减少5%的精神损耗。"))
					.component(new SpiritDamageReductionComponent(0.95F))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> LAMP = LcItems.register(REGISTER, "lamp_curios", "Lamp", "目灯",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(3)
					.temperance(3, 3)
					.justice(6, 6, 6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.lamp_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HORNET = LcItems.register(REGISTER, "hornet_curios", "Hornet", "黄蜂",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(2)
					.prudence(3)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> LAETITIA = LcItems.register(REGISTER, "laetitia_curios", "Laetitia", "蕾蒂希娅",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.prudence(4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HEAVEN = LcItems.register(REGISTER, "heaven_curios", "Heaven", "穿刺极乐",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(4)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.heaven_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> DIFFRACTION = LcItems.register(REGISTER, "diffraction_curios", "Diffraction", "虚无衍射体",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.prudence(6)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> DISCORD = LcItems.register(REGISTER, "discord_curios", "Discord", "不和",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(-10)
					.prudence(-10)
					.justice(20, 20, 20)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.discord_curios.description.0",
								"Each hit that would cause neither death nor panic has an 8% chance to deal no damage.",
								"每受到一次不会导致死亡或恐慌的伤害，都有8%的概率免疫此次伤害。"))
					.pending(CurioPendingTranslationKeys.DISCORD_PANIC)
					.component(new NonlethalImmunityComponent(0.08F))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> PINK = LcItems.register(REGISTER, "pink_curios", "Pink", "粉红军备",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.prudence(5)
					.justice(0, 0, 5)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.pink_curios.description.0",
								"Wearing the full Pink E.G.O set increases the Pink E.G.O weapon's attack power by 15%.",
								"装备全套“粉红军备”E.G.O时，E.G.O武器“粉红军备”的攻击力将提高15%。"),
						TranslationRegistry.register("item.lobecorp.pink_curios.description.1", "Weapon and armor synergy is available.", "武器与护甲联动已接通。"))
					.component(new WeaponDamageBonusComponent(new CurioEquipmentCondition(EgoWeaponItems.PINK, EgoArmorItems.PINK_SUIT), 0, 1.15F))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HYPOCRISY = LcItems.register(REGISTER, "hypocrisy_curios", "Hypocrisy", "伪善",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(3)
					.prudence(3)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> ADORATION = LcItems.register(REGISTER, "adoration_curios", "Adoration", "爱慕",
			new CurioBuilder()
					.slot("headwear")
					.enderMask(false)
					.fortitude(5)
					.prudence(10)
					.temperance(-5, -5)
					.justice(6, 6, 6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.adoration_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> STANDARD_TRAINING_EGO = LcItems.register(REGISTER, "standard_training_ego_curios", "Standard Training Ego", "教学用E.G.O",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.factory(EgoCurioItem::new));

	// TODO 依赖尚未实现的异想体收容工作系统。
	DeferredItem<EgoCurioItem> PENITENCE = LcItems.register(REGISTER, "penitence_curios", "Penitence", "忏悔",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.penitence_curios.description.0",
								"Increases the work success rate with One Sin and Hundreds of Good Deeds by 10%.",
								"对异想体“一罪与百善”进行工作的成功率提高10%"),
						TranslationRegistry.register("item.lobecorp.penitence_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：依赖尚未实现的异想体收容工作系统"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> IN_THE_NAME_OF_LOVE_AND_HATE = LcItems.register(REGISTER, "in_the_name_of_love_and_hate_curios", "In The Name Of Love And Hate", "以爱与恨之名",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.temperance(2, 2)
					.justice(4, 4, 4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.in_the_name_of_love_and_hate_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	// TODO 依赖尚未实现的异想体收容工作系统。
	DeferredItem<EgoCurioItem> BEAR_PAWS = LcItems.register(REGISTER, "bear_paws_curios", "Bear Paws", "熊熊抱",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.bear_paws_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：依赖尚未实现的异想体收容工作系统"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HORN = LcItems.register(REGISTER, "horn_curios", "Horn", "犄角",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> CHRISTMAS = LcItems.register(REGISTER, "christmas_curios", "Christmas", "悲惨圣诞",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(-4)
					.prudence(8)
					.justice(6, 6, 6)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> FAINT_AROMA = LcItems.register(REGISTER, "faint_aroma_curios", "Faint Aroma", "余香",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.temperance(0, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.faint_aroma_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SHEEP_IS_CLOTHING = LcItems.register(REGISTER, "sheep_is_clothing_curios", "Sheep Is Clothing", "羊皮",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(9)
					.prudence(-3)
					.description(TranslationRegistry.register("item.lobecorp.sheep_is_clothing_curios.description.0",
							"...That's why I was able to make it back here safely while that wolf went hungry!",
							"...这就是为什么我能在那匹狼饿着肚子的情况下安全回到这里！"), 0xFF0000)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> INSPIRED_BRAVERY_BLUE = LcItems.register(REGISTER, "inspired_bravery_blue_curios", "Inspired Bravery Blue", "内在勇气",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.justice(10, 10, 10)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.inspired_bravery_blue_curios.description.0",
								"As courage grows, anything becomes possible!", "勇气愈发强大，一切都成为可能！"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> RECKLESS_FOOLISHNESS_BLUE = LcItems.register(REGISTER, "reckless_foolishness_blue_curios", "Reckless Foolishness Blue", "匹夫之勇",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(-5)
					.justice(10, 10, 10)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.reckless_foolishness_blue_curios.description.0",
								"A brave warrior is always ready to charge into battle!", "充满勇气的战士时刻准备着冲锋陷阵！"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> RECKLESS_FOOLISHNESS_ORANGE = LcItems.register(REGISTER, "reckless_foolishness_orange_curios", "Reckless Foolishness Orange", "匹夫之勇",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(-10)
					.justice(15, 15, 15)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.reckless_foolishness_orange_curios.description.0",
								"Too much courage can lead to a terrible mistake.", "过度的勇气可能会铸成大错。"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> RECKLESS_FOOLISHNESS_RED = LcItems.register(REGISTER, "reckless_foolishness_red_curios", "Reckless Foolishness Red", "匹夫之勇",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(-20)
					.justice(20, 20, 20)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.reckless_foolishness_red_curios.description.0",
								"Reckless bravado will cost you everything.", "匹夫之勇，终将葬送一切。"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> BLACK_SWAN = LcItems.register(REGISTER, "black_swan_curios", "Black Swan", "黑天鹅",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(-4)
					.prudence(-4)
					.temperance(10, 10)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.black_swan_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> ENGULFING_DREAM = LcItems.register(REGISTER, "engulfing_dream_curios", "Engulfing Dream", "迷魂梦境",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> CHERRY_BLOSSOMS = LcItems.register(REGISTER, "cherry_blossoms_curios", "Cherry Blossoms", "落樱",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(2)
					.justice(2, 2, 2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> FEATHER_OF_HONOR = LcItems.register(REGISTER, "feather_of_honor_curios", "Feather Of Honor", "荣耀之羽",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.prudence(2)
					.justice(4, 4, 4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SO_CUTE = LcItems.register(REGISTER, "so_cute_curios", "So Cute", "超特么可爱！！！",
			new CurioBuilder()
					.slot("head")
					.enderMask(false)
					.fortitude(4)
					.temperance(-2, -2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.so_cute_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> BENEDICTION = LcItems.register(REGISTER, "benediction_curios", "Benediction", "祝福",
			new CurioBuilder()
					.slot("hindbrain")
					.enderMask(false)
					.fortitude(6)
					.prudence(6)
					.temperance(6, 6)
					.justice(6, 6, 6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.benediction_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> COMPREHENSION_EYE = LcItems.register(REGISTER, "comprehension_eye_curios", "Comprehension Eye", "理解",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.temperance(2, 2)
					.justice(2, 2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.comprehension_eye_curios.description.0", "Pending: the special eye accessory effect is undefined.", "待定义：理解眼饰专属效果。"))
					.pending(CurioPendingTranslationKeys.COMPREHENSION_EYE)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SOLITUDE = LcItems.register(REGISTER, "solitude_curios", "Solitude", "孤独",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.temperance(3, 3)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.solitude_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> DA_CAPO = LcItems.register(REGISTER, "da_capo_curios", "Da Capo", "Da Capo",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.temperance(4, 4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.da_capo_curios.description.0",
								"While wearing the Silent Orchestra's full E.G.O armor set, absorb all Spirit Damage and recover that much Rationality instead.",
								"穿戴“沉默乐团”的E.G.O全套护甲时，能够吸收精神伤害。（免疫所有精神伤害并将之转化为恢复精神值）"),
						TranslationRegistry.register("item.lobecorp.da_capo_curios.description.1", "Matching armor enables spirit absorption.", "配套护甲的精神吸收已接通。"),
						TranslationRegistry.register("item.lobecorp.da_capo_curios.description.2", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.component(new SpiritAbsorptionComponent(new CurioEquipmentCondition(null, EgoArmorItems.DA_CAPO_SUIT)))
					.factory(EgoCurioItem::new));

	// TODO 依赖尚未实现的异想体收容工作系统。
	DeferredItem<EgoCurioItem> GRINDER_MK4 = LcItems.register(REGISTER, "grinder_mk4_curios", "Grinder Mk4", "粉碎机Mk4",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.temperance(4, 4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.grinder_mk4_curios.description.0",
								"Increases the success rate of Insight work by 3%.", "洞察工作的成功率提高3%"),
						TranslationRegistry.register("item.lobecorp.grinder_mk4_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：依赖尚未实现的异想体收容工作系统"),
						TranslationRegistry.register("item.lobecorp.grinder_mk4_curios.description.2", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> RED_EYES = LcItems.register(REGISTER, "red_eyes_curios", "Red Eyes", "赤瞳",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.temperance(3, 3)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.red_eyes_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	// TODO 依赖尚未实现的异想体收容工作系统。
	DeferredItem<EgoCurioItem> JUSTITIA = LcItems.register(REGISTER, "justitia_curios", "Justitia", "正义裁决者",
			new CurioBuilder()
					.slot("eye")
					.enderMask(true)
					.justice(6, 6, 6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.justitia_curios.description.0",
								"Increases the success rate of Repression work by 6%.", "压迫工作的成功率提高6%"),
						TranslationRegistry.register("item.lobecorp.justitia_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：依赖尚未实现的异想体收容工作系统"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SMILE = LcItems.register(REGISTER, "smile_curios", "Smile", "笑靥",
			new CurioBuilder()
					.slot("eye")
					.enderMask(true)
					.fortitude(5)
					.prudence(5)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> CENSORED = LcItems.register(REGISTER, "censored_curios", "Censored", "CENSORED",
			new CurioBuilder()
					.slot("eye")
					.enderMask(true)
					.prudence(10)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> TODAY_IS_EXPRESSION = LcItems.register(REGISTER, "today_is_expression_curios", "Today Is Expression", "此刻的神色",
			new CurioBuilder()
					.slot("eye")
					.enderMask(true)
					.prudence(-2)
					.temperance(4, 4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.today_is_expression_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SOUND_OF_A_STAR = LcItems.register(REGISTER, "sound_of_a_star_curios", "Sound Of A Star", "新星之声",
			new CurioBuilder()
					.slot("eye")
					.enderMask(true)
					.justice(10, 10, 0)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> TOUGH = LcItems.register(REGISTER, "tough_curios", "Tough", "谢顶之灾",
			new CurioBuilder()
					.slot("eye")
					.enderMask(false)
					.justice(2, 2, 2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> COBALT_SCAR = LcItems.register(REGISTER, "cobalt_scar_curios", "Cobalt Scar", "郁蓝创痕",
			new CurioBuilder()
					.slot("face")
					.enderMask(false)
					.fortitude(4)
					.justice(2, 2, 2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> MIMICRY = LcItems.register(REGISTER, "mimicry_curios", "Mimicry", "拟态",
			new CurioBuilder()
					.slot("cheek")
					.enderMask(false)
					.fortitude(10)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.mimicry_curios.description.0",
								"Increases healing received by 5%.", "生命值治疗效果提高5%"))
					.component(new HealingBonusComponent(1.05F))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HARMONY = LcItems.register(REGISTER, "harmony_curios", "Harmony", "谐奏放射器",
			new CurioBuilder()
					.slot("cheek")
					.enderMask(false)
					.fortitude(8)
					.prudence(-4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.harmony_curios.description.0", "Restores 20% of spirit lost from damage.", "受到精神伤害时，返还实际精神损失的20%。"))
					.pending(CurioPendingTranslationKeys.HARMONY_SPEED)
					.component(new SpiritLossRefundComponent(0.2F))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> THOSE_WHO_KNOW_THE_CRUELTY_OF_WINTER_AND_THE_AROMA_OF_ROSES = LcItems.register(REGISTER, "those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios", "Those Who Know The Cruelty Of Winter And The Aroma Of Roses", "我深知严冬的残酷...和玫瑰的芬芳...",
			new CurioBuilder()
					.slot("cheek")
					.enderMask(false)
					.fortitude(6)
					.prudence(6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.0",
								"The roses bloom... the palace of snow crumbles...", "玫瑰盛开...雪宫崩塌..."),
						TranslationRegistry.register("item.lobecorp.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.1",
								"The laughing people never remembered...", "欢笑的人们不曾记得..."),
						TranslationRegistry.register("item.lobecorp.those_who_know_the_cruelty_of_winter_and_the_aroma_of_roses_curios.description.2",
								"the beauty who lay sleeping there...", "在那有位沉睡的美人..."))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> THE_SWORD_SHARPENED_WITH_TEARS = LcItems.register(REGISTER, "the_sword_sharpened_with_tears_curios", "The Sword Sharpened With Tears", "盈泪之剑",
			new CurioBuilder()
					.slot("cheek")
					.enderMask(false)
					.prudence(2)
					.justice(4, 4, 4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> REGRET = LcItems.register(REGISTER, "regret_curios", "Regret", "悔恨",
			new CurioBuilder()
					.slot("mask")
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> CRIMSON_SCAR = LcItems.register(REGISTER, "crimson_scar_curios", "Crimson Scar", "猩红创痕",
			new CurioBuilder()
					.slot("mask")
					.enderMask(false)
					.fortitude(2)
					.justice(4, 4, 4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> FOURTH_MATCH_FLAME = LcItems.register(REGISTER, "fourth_match_flame_curios", "Fourth Match Flame", "终末火柴之光",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.fortitude(4)
					.factory(EgoCurioItem::new));

	// TODO 收容工作减益尚缺工作系统；武器攻速联动已接通。
	DeferredItem<EgoCurioItem> SANGUINE_DESIRE = LcItems.register(REGISTER, "sanguine_desire_curios", "Sanguine Desire", "血之渴望",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.fortitude(4)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.sanguine_desire_curios.description.0",
								"Holding the Red Shoes' E.G.O weapon reduces both work success and work speed by 10 points and raises attack speed by 10 points.",
								"持有“红舞鞋”E.G.O武器时，降低10点成功率和工作速度，提高10点攻击速度。"),
						TranslationRegistry.register("item.lobecorp.sanguine_desire_curios.description.1", "Pending: containment work success and speed modifiers.", "待接入：收容工作成功率、工作速度降低10点"))
					.component(new ConditionalAttributeComponent(new CurioEquipmentCondition(EgoWeaponItems.SANGUINE_DESIRE, null),
							Attributes.ATTACK_SPEED, Lobecorp.id("equipment/sanguine_speed"), 0.1))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SODA = LcItems.register(REGISTER, "soda_curios", "Soda", "美味苏打",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.fortitude(2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> MAGIC_BULLET = LcItems.register(REGISTER, "magic_bullet_curios", "Magic Bullet", "魔弹",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.fortitude(-5)
					.prudence(-5)
					.justice(10, 10, 10)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.magic_bullet_curios.description.0",
								"Holding the Magic Bullet E.G.O weapon increases both maximum and minimum attack power by 3 points.",
								"持有“魔弹”E.G.O武器时，提高3点最大与最小攻击力。"),
						TranslationRegistry.register("item.lobecorp.magic_bullet_curios.description.1", "Magic Bullet weapon damage increases by 3.", "魔弹武器伤害提高3点。"))
					.component(new WeaponDamageBonusComponent(new CurioEquipmentCondition(EgoWeaponItems.MAGIC_BULLET, null), 3, 1))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> ECSTASY = LcItems.register(REGISTER, "ecstasy_curios", "Ecstasy", "沉醉",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.fortitude(5)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> LANTERN = LcItems.register(REGISTER, "lantern_curios", "Lantern", "诱捕幻灯",
			new CurioBuilder()
					.slot("mouth")
					.enderMask(false)
					.prudence(6)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> OUR_GALAXY = LcItems.register(REGISTER, "our_galaxy_curios", "Our Galaxy", "小小银河",
			new CurioBuilder()
					.slot("neck")
					.enderMask(false)
					.temperance(3, 3)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.our_galaxy_curios.description.0",
								"Periodically restores a small amount of the wearer's health.", "每隔一段时间为佩戴者恢复少量生命值。"),
						TranslationRegistry.register("item.lobecorp.our_galaxy_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.pending(CurioPendingTranslationKeys.OUR_GALAXY_RECOVERY)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> BEAK = LcItems.register(REGISTER, "beak_curios", "Beak", "小喙",
			new CurioBuilder()
					.slot("neck")
					.enderMask(false)
					.justice(2, 2, 2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> HARVEST = LcItems.register(REGISTER, "harvest_curios", "Harvest", "猎头长耙",
			new CurioBuilder()
					.slot("neck")
					.enderMask(false)
					.prudence(4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> PLEASURE = LcItems.register(REGISTER, "pleasure_curios", "Pleasure", "因乐癫狂",
			new CurioBuilder()
					.slot("neck")
					.enderMask(false)
					.prudence(10)
					.temperance(-6, -6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.pleasure_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> NOISE = LcItems.register(REGISTER, "noise_curios", "Noise", "噪音",
			new CurioBuilder()
					.slot("brooch")
					.enderMask(false)
					.justice(2, 2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.noise_curios.description.0",
								"Wearing the full Noise E.G.O armor set lowers maximum Rationality by 10 points and raises attack speed by 10 points.",
								"穿戴“噪音”E.G.O护甲全套时，减少10点最高精神值并增加10点攻击速度。"),
						TranslationRegistry.register("item.lobecorp.noise_curios.description.1", "Matching armor enables the rationality and attack speed synergy.", "配套护甲的精神上限与攻速联动已接通。"))
					.component(new ConditionalAttributeComponent(new CurioEquipmentCondition(null, EgoArmorItems.NOISE_SUIT),
							LcAttributes.MAX_RATIONALITY, Lobecorp.id("equipment/noise_spirit"), -10))
					.component(new ConditionalAttributeComponent(new CurioEquipmentCondition(null, EgoArmorItems.NOISE_SUIT),
							Attributes.ATTACK_SPEED, Lobecorp.id("equipment/noise_speed"), 0.1))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> LOGGING = LcItems.register(REGISTER, "logging_curios", "Logging", "伐木者",
			new CurioBuilder()
					.slot("brooch")
					.enderMask(false)
					.fortitude(2)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.logging_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> GREEN_STEM = LcItems.register(REGISTER, "green_stem_curios", "Green Stem", "绿色枝干",
			new CurioBuilder()
					.slot("brooch")
					.enderMask(false)
					.prudence(6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.green_stem_curios.description.0",
								"Holding the Green Stem E.G.O weapon increases both maximum and minimum attack power by 5 points.",
								"持有“绿色枝干”E.G.O武器时，最大与最小攻击力会提高5点。"),
						TranslationRegistry.register("item.lobecorp.green_stem_curios.description.1", "Green Stem weapon damage increases by 5.", "绿色枝干武器伤害提高5点。"))
					.component(new WeaponDamageBonusComponent(new CurioEquipmentCondition(EgoWeaponItems.GREEN_STEM, null), 5, 1))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> FRAGMENTS_FROM_SOMEWHERE = LcItems.register(REGISTER, "fragments_from_somewhere_curios", "Fragments From Somewhere", "彼方的裂片",
			new CurioBuilder()
					.slot("brooch")
					.enderMask(false)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.fragments_from_somewhere_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> MOONLIGHT = LcItems.register(REGISTER, "moonlight_curios", "Moonlight", "月光",
			new CurioBuilder()
					.slot("brooch")
					.enderMask(false)
					.fortitude(1)
					.prudence(1)
					.temperance(1, 1)
					.justice(1, 1, 1)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.moonlight_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	// TODO 依赖尚未实现的异想体收容工作系统。
	DeferredItem<EgoCurioItem> GOLD_RUSH = LcItems.register(REGISTER, "gold_rush_curios", "Gold Rush", "闪金冲锋",
			new CurioBuilder()
					.slot("hand")
					.enderMask(false)
					.fortitude(6)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.gold_rush_curios.description.0",
								"Increases the success rate of Instinct work by 6%.", "本能工作的成功率提高6%"),
						TranslationRegistry.register("item.lobecorp.gold_rush_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：依赖尚未实现的异想体收容工作系统"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> AMITA = LcItems.register(REGISTER, "amita_curios", "Amita", "无量",
			new CurioBuilder()
					.slot("hand")
					.enderMask(false)
					.fortitude(10)
					.prudence(-4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> WRIST_CUTTER = LcItems.register(REGISTER, "wrist_cutter_curios", "Wrist Cutter", "割腕者",
			new CurioBuilder()
					.slot("glove")
					.enderMask(false)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.wrist_cutter_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> SPORE = LcItems.register(REGISTER, "spore_curios", "Spore", "荧光菌孢",
			new CurioBuilder()
					.slot("glove")
					.enderMask(false)
					.prudence(5)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.spore_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> EXUVIAE = LcItems.register(REGISTER, "exuviae_curios", "Exuviae", "脱落之皮",
			new CurioBuilder()
					.slot("glove")
					.enderMask(false)
					.fortitude(5)
					.prudence(2)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> GAZE = LcItems.register(REGISTER, "gaze_curios", "Gaze", "凝视",
			new CurioBuilder()
					.slot("glove")
					.enderMask(false)
					.fortitude(4)
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> WINGBEAT = LcItems.register(REGISTER, "wingbeat_curios", "Wingbeat", "翅振",
			new CurioBuilder()
					.slot("glove")
					.enderMask(false)
					.temperance(2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.wingbeat_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<ComprehensionBackCurioItem> COMPREHENSION_BACK = LcItems.register(REGISTER, "comprehension_back_curios", "Comprehension Back", "理解",
			new CurioBuilder()
					.slot("back")
					.component(new BackSlotComponent(BackSlotComponent.Multiplicity.BILATERAL))
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.temperance(2, 2)
					.justice(2, 2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.comprehension_back_curios.description.0", "Tentacles automatically attack nearby enemies using the wearer's attack damage.", "触手自动攻击附近敌人，伤害使用佩戴者的攻击属性。"),
						TranslationRegistry.register("item.lobecorp.comprehension_back_curios.description.1", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.pending(CurioPendingTranslationKeys.COMPREHENSION_BACK_VERSION)
					.factory(ComprehensionBackCurioItem::new));

	DeferredItem<EgoCurioItem> SOLEMN_LAMENT = LcItems.register(REGISTER, "solemn_lament_curios", "Solemn Lament", "圣宣",
			new CurioBuilder()
					.slot("back")
					.component(new BackSlotComponent(BackSlotComponent.Multiplicity.UNIQUE))
					.enderMask(false)
					.fortitude(2)
					.prudence(2)
					.temperance(2, 2)
					.justice(2, 2, 2)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.solemn_lament_curios.description.0", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> THROUGH_THE_DARK_TWILIGHT = LcItems.register(REGISTER, "through_the_dark_twilight_curios", "Through The Dark Twilight", "破晓",
			new CurioBuilder()
					.slot("back")
					.component(new BackSlotComponent(BackSlotComponent.Multiplicity.UNIQUE))
					.enderMask(false)
					.fortitude(7)
					.prudence(7)
					.temperance(7, 7)
					.justice(7, 7, 7)
					.descriptions(
						TranslationRegistry.register("item.lobecorp.through_the_dark_twilight_curios.description.0",
								"At last the people overcame the darkness of twilight and stood ready to face the light of dawn.",
								"人们最终战胜了黄昏的黑暗，准备面对黎明的光辉。"),
						TranslationRegistry.register("item.lobecorp.through_the_dark_twilight_curios.description.1",
								"Does birdsong still echo through that shadowy forest?", "而在那片昏暗的森林中，鸟儿的叽喳鸣唱依旧响彻着吗？"),
						TranslationRegistry.register("item.lobecorp.through_the_dark_twilight_curios.description.2", "Pending: required weapon, armor or containment system is unavailable.", "待接入：收容工作成功率／速度属性"))
					.factory(EgoCurioItem::new));

	DeferredItem<EgoCurioItem> PARADISE_LOST = LcItems.register(REGISTER, "paradise_lost_curios", "Paradise Lost", "失乐园",
			new CurioBuilder()
					.slot("back")
					.component(new BackSlotComponent(BackSlotComponent.Multiplicity.UNIQUE))
					.enderMask(false)
					.fortitude(10)
					.prudence(10)
					.justice(10, 10, 10)
					.factory(EgoCurioItem::new));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	@FunctionalInterface
	interface ICurioFactory<T extends EgoCurioItem> {
		T create(Item.Properties properties, String slot, CurioAttributeModifiers modifiers, boolean enderMask,
		         List<ICurioComponent> components);
	}

	record Bonus(double health, double rationality, double breakSpeed, double knockback,
	                    double movementSpeed, double swimSpeed, double attackSpeed) {
		public CurioAttributeModifiers modifiers() {
			var builder = CurioAttributeModifiers.builder();
			add(builder, Attributes.MAX_HEALTH, health, 1);
			add(builder, LcAttributes.MAX_RATIONALITY, rationality, 1);
			add(builder, Attributes.BLOCK_BREAK_SPEED, breakSpeed, 0.02);
			add(builder, Attributes.ATTACK_KNOCKBACK, knockback, 0.015);
			add(builder, Attributes.MOVEMENT_SPEED, movementSpeed, 0.001);
			add(builder, NeoForgeMod.SWIM_SPEED, swimSpeed, 0.01);
			add(builder, Attributes.ATTACK_SPEED, attackSpeed, 0.01);
			return builder.build();
		}

		private static void add(CurioAttributeModifiers.Builder builder, Holder<Attribute> attribute, double value, double scale) {
			if (value != 0) {
				builder.addModifier(attribute, new AttributeModifier(Lobecorp.id("ego_curio"), value * scale,
						AttributeModifier.Operation.ADD_VALUE));
			}
		}
	}

	class CurioBuilder {
		private String slot;
		private Boolean enderMask;
		private double fortitude;
		private double prudence;
		private double breakSpeed;
		private double knockback;
		private double movementSpeed;
		private double swimSpeed;
		private double attackSpeed;
		private UnaryOperator<Item.Properties> tooltip = UnaryOperator.identity();
		private final List<ICurioComponent> components = new ArrayList<>();

		public CurioBuilder slot(String value) {
			slot = value;
			return this;
		}

		/// 必填：是否像南瓜头一样屏蔽末影人的注视。
		public CurioBuilder enderMask(boolean value) {
			enderMask = value;
			return this;
		}

		/// 未声明的属性不添加修饰符；下列方法只声明来源中存在的加成。
		public CurioBuilder fortitude(double value) {
			fortitude = value;
			return this;
		}

		public CurioBuilder prudence(double value) {
			prudence = value;
			return this;
		}

		public CurioBuilder temperance(double mining, double knockback) {
			breakSpeed = mining;
			this.knockback = knockback;
			return this;
		}

		public CurioBuilder justice(double movement, double swimming, double attack) {
			movementSpeed = movement;
			swimSpeed = swimming;
			attackSpeed = attack;
			return this;
		}

		/// 可选说明文字；省略时饰品没有附加描述。
		private CurioBuilder tooltip(UnaryOperator<Item.Properties> value) {
			tooltip = value;
			return this;
		}

		public CurioBuilder descriptions(String... translationKeys) {
			var lore = new ItemLore(Stream.of(translationKeys).<Component>map(Component::translatable).toList());
			return tooltip(properties -> properties.component(DataComponents.LORE, lore));
		}

		public CurioBuilder description(String translationKey, int color) {
			return tooltip(properties -> properties.component(DataComponents.LORE,
					new ItemLore(List.of(Component.translatable(translationKey).withColor(color)))));
		}

		public CurioBuilder component(ICurioComponent value) {
			components.add(value);
			return this;
		}

		public CurioBuilder pending(String translationKey) {
			components.add(new PendingCurioComponent(translationKey));
			return this;
		}

		public <T extends EgoCurioItem> Function<Item.Properties, T> factory(ICurioFactory<T> constructor) {
			if (slot == null || enderMask == null) {
				throw new IllegalStateException("E.G.O curio must declare slot and enderMask");
			}
			var modifiers = new Bonus(fortitude, prudence, breakSpeed, knockback, movementSpeed, swimSpeed, attackSpeed)
					.modifiers();
			var configure = tooltip;
			var capturedSlot = slot;
			var capturedComponents = List.copyOf(components);
			boolean capturedMask = enderMask;
			return properties -> constructor.create(configure.apply(properties), capturedSlot, modifiers, capturedMask, capturedComponents);
		}
	}
}
