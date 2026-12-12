package org.unitego.lobecorp.registry.world.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import org.jspecify.annotations.Nullable;
import java.util.List;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.DangerDamagePolicy;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.IArmorSuit;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import top.theillusivec4.curios.api.CurioAttributeModifiers;

import java.util.Map;

public interface EgoArmorItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredRegister.Items SUITS = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	Suit PENITENCE_SUIT = new SuitBuilder("penitence", "Penitence", "忏悔")
			.description(TranslationRegistry.register("armor_suit.lobecorp.penitence.description",
					"The thorns sting the wearer awake and shelter those who can still repent.",
					"荆棘以刺痛使人清醒，庇护仍知悔过之人。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.soda.description",
					"Light and comfortable as an aluminum shell, the armor carries a faint scent of sea salt.",
					"铝壳般的护甲轻巧舒适，带着一点海盐气息。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.wingbeat.description",
					"The two pairs of thin wings are a fairy prank. Perhaps the fairies will come to look after you.",
					"两对薄翼是妖精的玩笑，也许会招来它们的照料。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.standard_training_ego.description",
					"Issued to new managers for basic training.",
					"供新任主管进行基础训练。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.fourth_match_flame.description",
					"It was already charred black when extracted, yet it still works perfectly.",
					"提取时就已焦黑，性能依然完好。"))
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
			.geoArmor()
			.description(TranslationRegistry.register("armor_suit.lobecorp.in_the_name_of_love_and_hate.description",
					"At first the magical dress stirs a righteous urge to protect the world. Then comes the hatred.",
					"魔法裙先唤起护世的正义，随后传来恨意。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.red_eyes.description",
					"Spider eyes watch their prey from the dark. They may take control of the wearer, too.",
					"暗处的蛛眼监视猎物，也可能控制穿戴者。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.horn.description",
					"A scentless dahlia remembers its days in bloom and the day it withered.",
					"无香的大丽花记下昔日风华与凋零。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.solitude.description",
					"The armor hides a tender, fragile heart beneath its solitude.",
					"护甲把柔软脆弱的心藏在孤独之下。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.screaming_wedge.description",
					"Resentment coils around the armor. Only someone calm and kind can bear it.",
					"怨念盘在护甲上，冷静而温厚才可承受。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.noise.description",
					"The invisible electromagnetic armor recalls a forgotten moment in screams and a ringing in the ears.",
					"无形的电磁护甲以尖叫和耳鸣唤起被遗忘的一刻。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.wrist_cutter.description",
					"The grief stored in it can shield the mind from shock. It can also bring nightmares.",
					"积存悲痛可挡精神冲击，也可能招来噩梦。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.fragments_from_somewhere.description",
					"Put it on and you will see something long forgotten. What appears depends on who wears it.",
					"穿上后会看见遗忘之物，所见因人而异。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.regret.description",
					"A condemned prisoner's fury lingers in this straitjacket. When the straps bite, heed the warning.",
					"束缚衣存留死囚的愤怒，勒痛是警讯。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.beak.description",
					"Little by little, the bloodstained breastplate takes on the feel of something alive.",
					"染血胸板逐渐显露活物般的质感。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.lantern.description",
					"The armor still bears the fangs and the glowing lure.",
					"尖牙与发光诱饵仍在护甲上显露。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.today_is_expression.description",
					"The many expressions stitched onto the garment let a shy wearer hide their own.",
					"缀满表情的衣服替羞怯者掩住情绪。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.so_cute.description",
					"Its soft exterior does little to hide the claws or the beast that lurks beneath.",
					"柔软外表掩不住利爪和潜伏的兽性。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.life_for_a_daredevil.description",
					"The armor protects those who are truly prepared to die.",
					"护甲庇护真正做好赴死准备的人。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.engulfing_dream.description",
					"The warm wool lulls you to sleep. When you wake, the one you waited for is still gone.",
					"暖羊毛让人入睡，梦醒仍等不到故人。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.cherry_blossoms.description",
					"Dressed for cherry blossom viewing, you can forget your troubles for a while in the shade.",
					"赏樱衣装让人在树荫下暂忘愁绪。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.tough.description",
					"The leather jacket, too, accepts only bald wearers. It brings a certain detective to mind.",
					"皮夹克同样只认光头，令人想起那名警探。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.bear_paws.description",
					"The torn cloth and stuffing bear the marks of old embraces and of being left behind.",
					"破布和棉絮留着旧日拥抱与被遗弃的痕迹。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.sanguine_desire.description",
					"The lace dress calls to mind a young girl and a tragedy in a ballroom.",
					"蕾丝礼服让人想起少女与舞厅的悲剧。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.syrinx.description",
					"The crying inside the armor stills the thoughts of anyone who hears it.",
					"衣甲中的哭声让听者的思绪停滞。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.da_capo.description",
					"The splendid tailcoat awaits the applause of those who survive the finale.",
					"华丽燕尾服等待幸存听众在终曲后鼓掌。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.logging.description",
					"Its design recalls a woodcutter's axe, its edge always gleaming.",
					"沿袭伐木斧的意象及锋刃常亮的形象。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.frost_splinter.description",
					"A cloak made of snow keeps the cold at bay. Its warmth might even thaw a frozen heart.",
					"雪铸披风御寒，暖意或可解冻人心。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.grinder_mk4.description",
					"This otherwise spotless armor already bore bloodstains when it was extracted.",
					"整洁护甲自提取时便沾着血迹。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.christmas.description",
					"Put on this festive patchwork of hides and you may suddenly want to give gifts to strangers.",
					"穿上节庆拼皮，可能忽然想给陌生人送礼。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.hornet.description",
					"The kingdom's name may live on. The bees that died for it will be forgotten.",
					"王国也许留名，牺牲的蜂群却会被忘记。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.our_galaxy.description",
					"A galaxy lies hidden inside the pebble. Its stars light up at the sound of weeping.",
					"小石里藏着随哭声亮起的一片星河。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.laetitia.description",
					"The ribbons hold a smile and a wish never to say goodbye.",
					"缎带寄托笑意，也系着不愿别离的心情。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.solemn_lament.description",
					"The funeral dress calls for sincere mourning. Butterflies lie at rest in a lonely grave.",
					"送葬礼服要求诚心哀悼，孤坟长眠着蝴蝶。"))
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
			.geoArmor()
			.description(TranslationRegistry.register("armor_suit.lobecorp.magic_bullet.description",
					"The gear still holds enough power to send a magic bullet the length of a corridor.",
					"装备仍保留足以让魔弹横贯走廊的力量。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.black_swan.description",
					"Those suffering in the smoke and dust can only look at the old brooch to steady themselves.",
					"在烟尘里受苦的人只得看着旧胸针压住心绪。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.pleasure.description",
					"Once the powder from the thorns spreads far enough, the craving is hard to break.",
					"若棘刺粉末广泛传播，沉迷便难以止息。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.gaze.description",
					"A prying gaze never leaves its subject, making it difficult for an attacker to catch them unawares.",
					"窥视目光一直守着目标，令来袭者难以偷袭。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.harvest.description",
					"It carries the belongings of someone who sought wisdom, and the price they paid for it.",
					"承载求智者遗物与求知所付的代价。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.lamp.description",
					"Each eye on the armor grew for a life saved. All of them stare at the same spot.",
					"众多因救命而生的眼睛在护甲上凝视一处。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.green_stem.description",
					"Branches coil around the body and burn away an obsession once cast aside.",
					"缠身枝条灼烧被抛弃的执念。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.crimson_scar.description",
					"The mercenary lives to kill the wolf. She sees no road beyond her revenge.",
					"只为杀狼而活的佣兵看不到复仇之后的道路。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.cobalt_scar.description",
					"The cracks tell of past struggles. Battered as it is, the armor can still protect its wearer.",
					"裂痕见证争斗，残破护甲仍有防护能力。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.faint_aroma.description",
					"Flowers sprout from cracks in the ceramic shell. A severe mental shock can shatter it.",
					"陶壳裂缝冒出花朵，强精神冲击可使其碎裂。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.gold_rush.description",
					"Amber gems and gold tracery stir desires the wearer kept buried.",
					"琥珀宝石和金纹勾动穿戴者潜藏的渴望。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.spore.description",
					"Starlight reveals the beauty behind the giant mushroom, a sight some call a blessing.",
					"星光揭开巨蕈背后被视作恩赐的美。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.ecstasy.description",
					"Tiny needle marks dot the fabric beside patterns fit for a child's clothes.",
					"似孩童服饰的花纹旁散落着细小针痕。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.heaven.description",
					"An ancient god's wings stay spread for as long as someone is watching.",
					"目光为古老神祇保持双翼舒展。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.the_sword_sharpened_with_tears.description",
					"Tear tracks form an embroidered star chart, in the hope that someone will share the sorrow.",
					"泪痕绣成星图，寄望有人分担悲伤。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.exuviae.description",
					"Layers of scales absorb blows and grow back quickly when broken.",
					"多层鳞片挡住伤害，破裂后仍能迅速再生。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.feather_of_honor.description",
					"The armor shines as if ablaze. It gives off no heat, and the flames scarcely reach the heart.",
					"衣甲亮如燃烧却无热，火焰难抵内心。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.discord.description",
					"The shadow shields the wearer from injury. Someone else may pay the price.",
					"阴影挡住外伤，代价可能由另一人承受。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.moonlight.description",
					"The long, ink-dark gown leaves its wearer in a daze, as if drawing near the truth of the moon.",
					"墨色古典长裙让人恍惚，如同走近月亮的真相。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.hypocrisy.description",
					"The evergreen robe bears a hollow blessing. Nature cares little whether it is a blessing or a curse.",
					"常青袍披着虚伪赐福，自然不问祝福或诅咒。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.amita.description",
					"Worn patches bear witness to years of penance. The cloth smells of earth and fire.",
					"破旧补丁留下苦修痕迹，衣中有泥土和火气。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.mimicry.description",
					"The imitation skin protects the flesh beneath it, even as it erodes the wearer's feelings for humanity.",
					"拟人表皮保护血肉，也消磨对人类的情感。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.paradise_lost.description",
					"The armor answers prayers with a promise that the faithful shall have life in its name.",
					"护甲回应祈祷，许诺信徒将以其名获得生命。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.justitia.description",
					"The bandages conceal a past best left buried and a fairy tale of peace.",
					"绷带遮住不愿揭开的往事与和平童话。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.twilight.description",
					"Three birds joined forces against the beast. The wearer must have the resolve to enter the Black Forest.",
					"三鸟联手抵御野兽，穿戴者要有进入黑森林的决心。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.smile.description",
					"The faces of the dead take blows for the wearer. Now and then, one still groans.",
					"死者的脸替穿戴者挡击，仍偶有呻吟。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.sound_of_a_star.description",
					"A fragment of the core points to the place where everyone will one day return.",
					"核心碎片指向众人终将回归之处。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.adoration.description",
					"The coat of slime gives a false sense of security. Wear it too long and it may never come off.",
					"黏液衣令人误感安心，久穿可能无法脱下。"))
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
			.description(TranslationRegistry.register("armor_suit.lobecorp.pink.description",
					"The pink uniform holds many kinds of ammunition and puts its wearer at ease.",
					"粉红军服能收纳多种弹药，也能使人安心。"))
			.level(DangerLevel.ALEPH)
			.physics(0.5)
			.spirit(0.3)
			.erosion(0.4)
			.soul(1.0)
			.register();
	DeferredItem<EgoArmorItem> PINK_CHESTPLATE = PINK_SUIT.chestplate();
	DeferredItem<EgoArmorItem> PINK_LEGGINGS = PINK_SUIT.leggings();
	DeferredItem<EgoArmorItem> PINK_BOOTS = PINK_SUIT.boots();

	private static Suit registerSuit(String id, String english, String chinese, DangerLevel level, Resistance resistance,
	                                 @Nullable String descriptionKey, boolean geoArmor) {
		var name = Component.translatableWithFallback(TranslationRegistry.register("armor_suit.lobecorp." + id, english, chinese), english);
		return new Suit(id, name, english, chinese, level, resistance, descriptionKey, geoArmor);
	}

	private static DeferredItem<EgoArmorItem> registerPiece(String id, Component name, String english, String chinese, DangerLevel level,
	                                                        Resistance resistance, @Nullable String descriptionKey,
	                                                        ArmorType type, String suffix, String enSuffix, String cnSuffix) {
		var attributes = resistance.attributes(level, type);
		return LcItems.register(REGISTER, id + "_" + suffix, english + " " + enSuffix, chinese + "·" + cnSuffix,
				properties -> {
					if (descriptionKey != null) {
						properties.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(descriptionKey))));
					}
					return new EgoArmorItem(DangerLevelUtil.withLevel(properties, level)
						.stacksTo(1)
						.fireResistant()
						.enchantable(9)
						.setNoCombineRepair()
						.component(LcDataComponents.VIRTUE_REQUIREMENTS.get(), VirtueRequirements.NONE)
						.attributes(attributes), id, type, name);
				});
	}

	static void init(IEventBus bus) {
		EquipmentLinks.PINK_SUIT.bind((wearer, weapon) -> PINK_SUIT.matches(wearer));
		EquipmentLinks.DA_CAPO_SUIT.bind((wearer, weapon) -> DA_CAPO_SUIT.matches(wearer));
		EquipmentLinks.NOISE_SUIT.bind((wearer, weapon) -> NOISE_SUIT.matches(wearer));
		REGISTER.register(bus);
		SUITS.register(bus);
	}

	class Suit implements IArmorSuit {
		private final DeferredItem<EgoArmorItem> chestplate;
		private final DeferredItem<EgoArmorItem> leggings;
		private final DeferredItem<EgoArmorItem> boots;
		private final DeferredItem<EgoArmorSuitItem> item;

		private Suit(String id, Component name, String english, String chinese, DangerLevel level,
		             Resistance resistance, @Nullable String descriptionKey, boolean geoArmor) {
			chestplate = registerPiece(id, name, english, chinese, level, resistance, descriptionKey, ArmorType.CHESTPLATE, "chestplate", "Chestplate", "胸甲");
			leggings = registerPiece(id, name, english, chinese, level, resistance, descriptionKey, ArmorType.LEGGINGS, "leggings", "Leggings", "护腿");
			boots = registerPiece(id, name, english, chinese, level, resistance, descriptionKey, ArmorType.BOOTS, "boots", "Boots", "靴子");
			var appearance = geoArmor ? new EgoArmorSuitSpec.Appearance(
					Lobecorp.id("geckolib/models/armor/" + id + ".geo.json"),
					Lobecorp.id("geckolib/textures/armor/" + id + ".png")) : null;
			var spec = new EgoArmorSuitSpec(level, Map.of(
					LcDamageType.PHYSICS, resistance.physics(), LcDamageType.SPIRIT, resistance.spirit(),
					LcDamageType.EROSION, resistance.erosion(), LcDamageType.THE_SOUL, resistance.soul()),
					DangerDamagePolicy.NEUTRAL, EgoArmorSuitSpec.EquipmentEffect.NONE, appearance, this);
			item = LcItems.register(SUITS, id + "_suit", english, chinese, properties -> {
				if (descriptionKey != null) {
					properties.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(descriptionKey))));
				}
				return new EgoArmorSuitItem(properties.component(LcDataComponents.VIRTUE_REQUIREMENTS.get(), VirtueRequirements.NONE), spec);
			});
		}

		public DeferredItem<EgoArmorItem> chestplate() {
			return chestplate;
		}

		public DeferredItem<EgoArmorItem> leggings() {
			return leggings;
		}

		public DeferredItem<EgoArmorItem> boots() {
			return boots;
		}

		public DeferredItem<EgoArmorSuitItem> item() {
			return item;
		}

		public List<DeferredItem<EgoArmorItem>> legacyPieces() {
			return List.of(chestplate, leggings, boots);
		}

		public CurioAttributeModifiers nativeModifiers(DangerLevel level, @Nullable LivingEntity wearer) {
			var material = MaterialValues.forLevel(level);
			var modifiers = CurioAttributeModifiers.builder();
			for (var piece : legacyPieces()) {
				var type = piece.get().armorType();
				if (wearer != null && EgoArmorSuitUtil.legacyArmor(wearer, type.getSlot()) != null) {
					continue;
				}

				var id = piece.getId().withPath(path -> path + "_suit_bonus");
				modifiers.addModifier(Attributes.ARMOR, new AttributeModifier(id, material.defense(type), AttributeModifier.Operation.ADD_VALUE));
				modifiers.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, material.toughness(), AttributeModifier.Operation.ADD_VALUE));
				if (material.knockback() != 0) {
					modifiers.addModifier(Attributes.KNOCKBACK_RESISTANCE,
							new AttributeModifier(id, material.knockback(), AttributeModifier.Operation.ADD_VALUE));
				}
			}
			return modifiers.build();
		}

		@Override
		public boolean matches(LivingEntity entity) {
			var equipped = EgoArmorSuitUtil.equipped(entity);
			if (equipped.isPresent()) {
				var stack = equipped.get().stack();
				return stack.getItem() instanceof EgoArmorSuitItem item
						&& item.spec().synergySuit() == this && item.isActive(entity, stack);
			}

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
			var modifierId = EgoArmorItem.modifierId(type);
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
			builder.add(attribute, new AttributeModifier(EgoArmorItem.modifierId(type),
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
		private @Nullable String descriptionKey;
		private boolean geoArmor;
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

		public SuitBuilder physics(double value) {
			physics = value;
			return this;
		}

		public SuitBuilder description(String key) {
			descriptionKey = key;
			return this;
		}

		public SuitBuilder geoArmor() {
			geoArmor = true;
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
			return registerSuit(id, english, chinese, level, new Resistance(physics, spirit, erosion, soul), descriptionKey, geoArmor);
		}
	}
}
