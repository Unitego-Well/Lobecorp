package org.unitego.lobecorp.registry.world.item;

import top.theillusivec4.curios.api.CuriosDataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.egoequipment.SuitCatalog;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.DangerDamagePolicy;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.world.item.equipment.armor.IArmorSuit;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec;
import org.unitego.seedoflight.api.combat.QueryActiveSuitEvent;
import top.theillusivec4.curios.api.CurioAttributeModifiers;

import java.util.List;
import java.util.Map;

public interface EgoArmorItems {
	Map<Identifier, Suit> SUITS = new java.util.LinkedHashMap<>();

	static Suit suit(ItemStack stack) {
		return SuitCatalog.find(stack).map(definition -> SUITS.get(
				Identifier.fromNamespaceAndPath("ego_equipment", definition.name() + "_suit"))).orElse(null);
	}

	static List<DeferredItem<Item>> entries() {
		return SUITS.values().stream().map(Suit::item).toList();
	}
	Suit PENITENCE_SUIT = new Suit("penitence", "Penitence", "忏悔",
			TranslationRegistry.register("armor_suit.ego_equipment.penitence.description",
					"The thorns sting the wearer awake and shelter those who can still repent.",
					"荆棘以刺痛使人清醒，庇护仍知悔过之人。"));
	Suit SODA_SUIT = new Suit("soda", "Soda", "美味苏打",
			TranslationRegistry.register("armor_suit.ego_equipment.soda.description",
					"Light and comfortable as an aluminum shell, the armor carries a faint scent of sea salt.",
					"铝壳般的护甲轻巧舒适，带着一点海盐气息。"));
	Suit WINGBEAT_SUIT = new Suit("wingbeat", "Wingbeat", "翅振",
			TranslationRegistry.register("armor_suit.ego_equipment.wingbeat.description",
					"The two pairs of thin wings are a fairy prank. Perhaps the fairies will come to look after you.",
					"两对薄翼是妖精的玩笑，也许会招来它们的照料。"));
	Suit STANDARD_TRAINING_EGO_SUIT = new Suit("standard_training_ego", "Standard Training Ego", "教学用E.G.O",
			TranslationRegistry.register("armor_suit.ego_equipment.standard_training_ego.description",
					"Issued to new managers for basic training.",
					"供新任主管进行基础训练。"));
	Suit FOURTH_MATCH_FLAME_SUIT = new Suit("fourth_match_flame", "Fourth Match Flame", "终末火柴之光",
			TranslationRegistry.register("armor_suit.ego_equipment.fourth_match_flame.description",
					"It was already charred black when extracted, yet it still works perfectly.",
					"提取时就已焦黑，性能依然完好。"));
	Suit IN_THE_NAME_OF_LOVE_AND_HATE_SUIT = new Suit("in_the_name_of_love_and_hate", "In The Name Of Love And Hate", "以爱与恨之名",
			TranslationRegistry.register("armor_suit.ego_equipment.in_the_name_of_love_and_hate.description",
					"At first the magical dress stirs a righteous urge to protect the world. Then comes the hatred.",
					"魔法裙先唤起护世的正义，随后传来恨意。"));
	Suit RED_EYES_SUIT = new Suit("red_eyes", "Red Eyes", "赤瞳",
			TranslationRegistry.register("armor_suit.ego_equipment.red_eyes.description",
					"Spider eyes watch their prey from the dark. They may take control of the wearer, too.",
					"暗处的蛛眼监视猎物，也可能控制穿戴者。"));
	Suit HORN_SUIT = new Suit("horn", "Horn", "犄角",
			TranslationRegistry.register("armor_suit.ego_equipment.horn.description",
					"A scentless dahlia remembers its days in bloom and the day it withered.",
					"无香的大丽花记下昔日风华与凋零。"));
	Suit SOLITUDE_SUIT = new Suit("solitude", "Solitude", "孤独",
			TranslationRegistry.register("armor_suit.ego_equipment.solitude.description",
					"The armor hides a tender, fragile heart beneath its solitude.",
					"护甲把柔软脆弱的心藏在孤独之下。"));
	Suit SCREAMING_WEDGE_SUIT = new Suit("screaming_wedge", "Screaming Wedge", "刺耳嚎叫",
			TranslationRegistry.register("armor_suit.ego_equipment.screaming_wedge.description",
					"Resentment coils around the armor. Only someone calm and kind can bear it.",
					"怨念盘在护甲上，冷静而温厚才可承受。"));
	Suit NOISE_SUIT = new Suit("noise", "Noise", "噪音",
			TranslationRegistry.register("armor_suit.ego_equipment.noise.description",
					"The invisible electromagnetic armor recalls a forgotten moment in screams and a ringing in the ears.",
					"无形的电磁护甲以尖叫和耳鸣唤起被遗忘的一刻。"));
	Suit WRIST_CUTTER_SUIT = new Suit("wrist_cutter", "Wrist Cutter", "割腕者",
			TranslationRegistry.register("armor_suit.ego_equipment.wrist_cutter.description",
					"The grief stored in it can shield the mind from shock. It can also bring nightmares.",
					"积存悲痛可挡精神冲击，也可能招来噩梦。"));
	Suit FRAGMENTS_FROM_SOMEWHERE_SUIT = new Suit("fragments_from_somewhere", "Fragments From Somewhere", "彼方的裂片",
			TranslationRegistry.register("armor_suit.ego_equipment.fragments_from_somewhere.description",
					"Put it on and you will see something long forgotten. What appears depends on who wears it.",
					"穿上后会看见遗忘之物，所见因人而异。"));
	Suit REGRET_SUIT = new Suit("regret", "Regret", "悔恨",
			TranslationRegistry.register("armor_suit.ego_equipment.regret.description",
					"A condemned prisoner's fury lingers in this straitjacket. When the straps bite, heed the warning.",
					"束缚衣存留死囚的愤怒，勒痛是警讯。"));
	Suit BEAK_SUIT = new Suit("beak", "Beak", "小喙",
			TranslationRegistry.register("armor_suit.ego_equipment.beak.description",
					"Little by little, the bloodstained breastplate takes on the feel of something alive.",
					"染血胸板逐渐显露活物般的质感。"));
	Suit LANTERN_SUIT = new Suit("lantern", "Lantern", "诱捕幻灯",
			TranslationRegistry.register("armor_suit.ego_equipment.lantern.description",
					"The armor still bears the fangs and the glowing lure.",
					"尖牙与发光诱饵仍在护甲上显露。"));
	Suit TODAY_IS_EXPRESSION_SUIT = new Suit("today_is_expression", "Today Is Expression", "此刻的神色",
			TranslationRegistry.register("armor_suit.ego_equipment.today_is_expression.description",
					"The many expressions stitched onto the garment let a shy wearer hide their own.",
					"缀满表情的衣服替羞怯者掩住情绪。"));
	Suit SO_CUTE_SUIT = new Suit("so_cute", "So Cute", "超特么可爱！！！",
			TranslationRegistry.register("armor_suit.ego_equipment.so_cute.description",
					"Its soft exterior does little to hide the claws or the beast that lurks beneath.",
					"柔软外表掩不住利爪和潜伏的兽性。"));
	Suit LIFE_FOR_A_DAREDEVIL_SUIT = new Suit("life_for_a_daredevil", "Life For A Daredevil", "决死之心",
			TranslationRegistry.register("armor_suit.ego_equipment.life_for_a_daredevil.description",
					"The armor protects those who are truly prepared to die.",
					"护甲庇护真正做好赴死准备的人。"));
	Suit ENGULFING_DREAM_SUIT = new Suit("engulfing_dream", "Engulfing Dream", "迷魂梦境",
			TranslationRegistry.register("armor_suit.ego_equipment.engulfing_dream.description",
					"The warm wool lulls you to sleep. When you wake, the one you waited for is still gone.",
					"暖羊毛让人入睡，梦醒仍等不到故人。"));
	Suit CHERRY_BLOSSOMS_SUIT = new Suit("cherry_blossoms", "Cherry Blossoms", "落樱",
			TranslationRegistry.register("armor_suit.ego_equipment.cherry_blossoms.description",
					"Dressed for cherry blossom viewing, you can forget your troubles for a while in the shade.",
					"赏樱衣装让人在树荫下暂忘愁绪。"));
	Suit TOUGH_SUIT = new Suit("tough", "Tough", "谢顶之灾",
			TranslationRegistry.register("armor_suit.ego_equipment.tough.description",
					"The leather jacket, too, accepts only bald wearers. It brings a certain detective to mind.",
					"皮夹克同样只认光头，令人想起那名警探。"));
	Suit BEAR_PAWS_SUIT = new Suit("bear_paws", "Bear Paws", "熊熊抱",
			TranslationRegistry.register("armor_suit.ego_equipment.bear_paws.description",
					"The torn cloth and stuffing bear the marks of old embraces and of being left behind.",
					"破布和棉絮留着旧日拥抱与被遗弃的痕迹。"));
	Suit SANGUINE_DESIRE_SUIT = new Suit("sanguine_desire", "Sanguine Desire", "血之渴望",
			TranslationRegistry.register("armor_suit.ego_equipment.sanguine_desire.description",
					"The lace dress calls to mind a young girl and a tragedy in a ballroom.",
					"蕾丝礼服让人想起少女与舞厅的悲剧。"));
	Suit SYRINX_SUIT = new Suit("syrinx", "Syrinx", "泣婴",
			TranslationRegistry.register("armor_suit.ego_equipment.syrinx.description",
					"The crying inside the armor stills the thoughts of anyone who hears it.",
					"衣甲中的哭声让听者的思绪停滞。"));
	Suit DA_CAPO_SUIT = new Suit("da_capo", "Da Capo", "Da Capo",
			TranslationRegistry.register("armor_suit.ego_equipment.da_capo.description",
					"The splendid tailcoat awaits the applause of those who survive the finale.",
					"华丽燕尾服等待幸存听众在终曲后鼓掌。"));
	Suit LOGGING_SUIT = new Suit("logging", "Logging", "伐木者",
			TranslationRegistry.register("armor_suit.ego_equipment.logging.description",
					"Its design recalls a woodcutter's axe, its edge always gleaming.",
					"沿袭伐木斧的意象及锋刃常亮的形象。"));
	Suit FROST_SPLINTER_SUIT = new Suit("frost_splinter", "Frost Splinter", "霜之碎片",
			TranslationRegistry.register("armor_suit.ego_equipment.frost_splinter.description",
					"A cloak made of snow keeps the cold at bay. Its warmth might even thaw a frozen heart.",
					"雪铸披风御寒，暖意或可解冻人心。"));
	Suit GRINDER_MK4_SUIT = new Suit("grinder_mk4", "Grinder Mk4", "粉碎机Mk4",
			TranslationRegistry.register("armor_suit.ego_equipment.grinder_mk4.description",
					"This otherwise spotless armor already bore bloodstains when it was extracted.",
					"整洁护甲自提取时便沾着血迹。"));
	Suit CHRISTMAS_SUIT = new Suit("christmas", "Christmas", "悲惨圣诞",
			TranslationRegistry.register("armor_suit.ego_equipment.christmas.description",
					"Put on this festive patchwork of hides and you may suddenly want to give gifts to strangers.",
					"穿上节庆拼皮，可能忽然想给陌生人送礼。"));
	Suit HORNET_SUIT = new Suit("hornet", "Hornet", "黄蜂",
			TranslationRegistry.register("armor_suit.ego_equipment.hornet.description",
					"The kingdom's name may live on. The bees that died for it will be forgotten.",
					"王国也许留名，牺牲的蜂群却会被忘记。"));
	Suit OUR_GALAXY_SUIT = new Suit("our_galaxy", "Our Galaxy", "小小银河",
			TranslationRegistry.register("armor_suit.ego_equipment.our_galaxy.description",
					"A galaxy lies hidden inside the pebble. Its stars light up at the sound of weeping.",
					"小石里藏着随哭声亮起的一片星河。"));
	Suit LAETITIA_SUIT = new Suit("laetitia", "Laetitia", "蕾蒂希娅",
			TranslationRegistry.register("armor_suit.ego_equipment.laetitia.description",
					"The ribbons hold a smile and a wish never to say goodbye.",
					"缎带寄托笑意，也系着不愿别离的心情。"));
	Suit SOLEMN_LAMENT_SUIT = new Suit("solemn_lament", "Solemn Lament", "圣宣",
			TranslationRegistry.register("armor_suit.ego_equipment.solemn_lament.description",
					"The funeral dress calls for sincere mourning. Butterflies lie at rest in a lonely grave.",
					"送葬礼服要求诚心哀悼，孤坟长眠着蝴蝶。"));
	Suit MAGIC_BULLET_SUIT = new Suit("magic_bullet", "Magic Bullet", "魔弹",
			TranslationRegistry.register("armor_suit.ego_equipment.magic_bullet.description",
					"The gear still holds enough power to send a magic bullet the length of a corridor.",
					"装备仍保留足以让魔弹横贯走廊的力量。"));
	Suit BLACK_SWAN_SUIT = new Suit("black_swan", "Black Swan", "黑天鹅",
			TranslationRegistry.register("armor_suit.ego_equipment.black_swan.description",
					"Those suffering in the smoke and dust can only look at the old brooch to steady themselves.",
					"在烟尘里受苦的人只得看着旧胸针压住心绪。"));
	Suit PLEASURE_SUIT = new Suit("pleasure", "Pleasure", "因乐癫狂",
			TranslationRegistry.register("armor_suit.ego_equipment.pleasure.description",
					"Once the powder from the thorns spreads far enough, the craving is hard to break.",
					"若棘刺粉末广泛传播，沉迷便难以止息。"));
	Suit GAZE_SUIT = new Suit("gaze", "Gaze", "凝视",
			TranslationRegistry.register("armor_suit.ego_equipment.gaze.description",
					"A prying gaze never leaves its subject, making it difficult for an attacker to catch them unawares.",
					"窥视目光一直守着目标，令来袭者难以偷袭。"));
	Suit HARVEST_SUIT = new Suit("harvest", "Harvest", "猎头长耙",
			TranslationRegistry.register("armor_suit.ego_equipment.harvest.description",
					"It carries the belongings of someone who sought wisdom, and the price they paid for it.",
					"承载求智者遗物与求知所付的代价。"));
	Suit LAMP_SUIT = new Suit("lamp", "Lamp", "目灯",
			TranslationRegistry.register("armor_suit.ego_equipment.lamp.description",
					"Each eye on the armor grew for a life saved. All of them stare at the same spot.",
					"众多因救命而生的眼睛在护甲上凝视一处。"));
	Suit GREEN_STEM_SUIT = new Suit("green_stem", "Green Stem", "绿色枝干",
			TranslationRegistry.register("armor_suit.ego_equipment.green_stem.description",
					"Branches coil around the body and burn away an obsession once cast aside.",
					"缠身枝条灼烧被抛弃的执念。"));
	Suit CRIMSON_SCAR_SUIT = new Suit("crimson_scar", "Crimson Scar", "猩红创痕",
			TranslationRegistry.register("armor_suit.ego_equipment.crimson_scar.description",
					"The mercenary lives to kill the wolf. She sees no road beyond her revenge.",
					"只为杀狼而活的佣兵看不到复仇之后的道路。"));
	Suit COBALT_SCAR_SUIT = new Suit("cobalt_scar", "Cobalt Scar", "郁蓝创痕",
			TranslationRegistry.register("armor_suit.ego_equipment.cobalt_scar.description",
					"The cracks tell of past struggles. Battered as it is, the armor can still protect its wearer.",
					"裂痕见证争斗，残破护甲仍有防护能力。"));
	Suit FAINT_AROMA_SUIT = new Suit("faint_aroma", "Faint Aroma", "余香",
			TranslationRegistry.register("armor_suit.ego_equipment.faint_aroma.description",
					"Flowers sprout from cracks in the ceramic shell. A severe mental shock can shatter it.",
					"陶壳裂缝冒出花朵，强精神冲击可使其碎裂。"));
	Suit GOLD_RUSH_SUIT = new Suit("gold_rush", "Gold Rush", "闪金冲锋",
			TranslationRegistry.register("armor_suit.ego_equipment.gold_rush.description",
					"Amber gems and gold tracery stir desires the wearer kept buried.",
					"琥珀宝石和金纹勾动穿戴者潜藏的渴望。"));
	Suit SPORE_SUIT = new Suit("spore", "Spore", "荧光菌孢",
			TranslationRegistry.register("armor_suit.ego_equipment.spore.description",
					"Starlight reveals the beauty behind the giant mushroom, a sight some call a blessing.",
					"星光揭开巨蕈背后被视作恩赐的美。"));
	Suit ECSTASY_SUIT = new Suit("ecstasy", "Ecstasy", "沉醉",
			TranslationRegistry.register("armor_suit.ego_equipment.ecstasy.description",
					"Tiny needle marks dot the fabric beside patterns fit for a child's clothes.",
					"似孩童服饰的花纹旁散落着细小针痕。"));
	Suit HEAVEN_SUIT = new Suit("heaven", "Heaven", "穿刺极乐",
			TranslationRegistry.register("armor_suit.ego_equipment.heaven.description",
					"An ancient god's wings stay spread for as long as someone is watching.",
					"目光为古老神祇保持双翼舒展。"));
	Suit THE_SWORD_SHARPENED_WITH_TEARS_SUIT = new Suit("the_sword_sharpened_with_tears", "The Sword Sharpened With Tears", "盈泪之剑",
			TranslationRegistry.register("armor_suit.ego_equipment.the_sword_sharpened_with_tears.description",
					"Tear tracks form an embroidered star chart, in the hope that someone will share the sorrow.",
					"泪痕绣成星图，寄望有人分担悲伤。"));
	Suit EXUVIAE_SUIT = new Suit("exuviae", "Exuviae", "脱落之皮",
			TranslationRegistry.register("armor_suit.ego_equipment.exuviae.description",
					"Layers of scales absorb blows and grow back quickly when broken.",
					"多层鳞片挡住伤害，破裂后仍能迅速再生。"));
	Suit FEATHER_OF_HONOR_SUIT = new Suit("feather_of_honor", "Feather Of Honor", "荣耀之羽",
			TranslationRegistry.register("armor_suit.ego_equipment.feather_of_honor.description",
					"The armor shines as if ablaze. It gives off no heat, and the flames scarcely reach the heart.",
					"衣甲亮如燃烧却无热，火焰难抵内心。"));
	Suit DISCORD_SUIT = new Suit("discord", "Discord", "不和",
			TranslationRegistry.register("armor_suit.ego_equipment.discord.description",
					"The shadow shields the wearer from injury. Someone else may pay the price.",
					"阴影挡住外伤，代价可能由另一人承受。"));
	Suit MOONLIGHT_SUIT = new Suit("moonlight", "Moonlight", "月光",
			TranslationRegistry.register("armor_suit.ego_equipment.moonlight.description",
					"The long, ink-dark gown leaves its wearer in a daze, as if drawing near the truth of the moon.",
					"墨色古典长裙让人恍惚，如同走近月亮的真相。"));
	Suit HYPOCRISY_SUIT = new Suit("hypocrisy", "Hypocrisy", "伪善",
			TranslationRegistry.register("armor_suit.ego_equipment.hypocrisy.description",
					"The evergreen robe bears a hollow blessing. Nature cares little whether it is a blessing or a curse.",
					"常青袍披着虚伪赐福，自然不问祝福或诅咒。"));
	Suit AMITA_SUIT = new Suit("amita", "Amita", "无量",
			TranslationRegistry.register("armor_suit.ego_equipment.amita.description",
					"Worn patches bear witness to years of penance. The cloth smells of earth and fire.",
					"破旧补丁留下苦修痕迹，衣中有泥土和火气。"));
	Suit MIMICRY_SUIT = new Suit("mimicry", "Mimicry", "拟态",
			TranslationRegistry.register("armor_suit.ego_equipment.mimicry.description",
					"The imitation skin protects the flesh beneath it, even as it erodes the wearer's feelings for humanity.",
					"拟人表皮保护血肉，也消磨对人类的情感。"));
	Suit PARADISE_LOST_SUIT = new Suit("paradise_lost", "Paradise Lost", "失乐园",
			TranslationRegistry.register("armor_suit.ego_equipment.paradise_lost.description",
					"The armor answers prayers with a promise that the faithful shall have life in its name.",
					"护甲回应祈祷，许诺信徒将以其名获得生命。"));
	Suit JUSTITIA_SUIT = new Suit("justitia", "Justitia", "正义裁决者",
			TranslationRegistry.register("armor_suit.ego_equipment.justitia.description",
					"The bandages conceal a past best left buried and a fairy tale of peace.",
					"绷带遮住不愿揭开的往事与和平童话。"));
	Suit TWILIGHT_SUIT = new Suit("twilight", "Twilight", "薄暝",
			TranslationRegistry.register("armor_suit.ego_equipment.twilight.description",
					"Three birds joined forces against the beast. The wearer must have the resolve to enter the Black Forest.",
					"三鸟联手抵御野兽，穿戴者要有进入黑森林的决心。"));
	Suit SMILE_SUIT = new Suit("smile", "Smile", "笑靥",
			TranslationRegistry.register("armor_suit.ego_equipment.smile.description",
					"The faces of the dead take blows for the wearer. Now and then, one still groans.",
					"死者的脸替穿戴者挡击，仍偶有呻吟。"));
	Suit SOUND_OF_A_STAR_SUIT = new Suit("sound_of_a_star", "Sound Of A Star", "新星之声",
			TranslationRegistry.register("armor_suit.ego_equipment.sound_of_a_star.description",
					"A fragment of the core points to the place where everyone will one day return.",
					"核心碎片指向众人终将回归之处。"));
	Suit ADORATION_SUIT = new Suit("adoration", "Adoration", "爱慕",
			TranslationRegistry.register("armor_suit.ego_equipment.adoration.description",
					"The coat of slime gives a false sense of security. Wear it too long and it may never come off.",
					"黏液衣令人误感安心，久穿可能无法脱下。"));
	Suit PINK_SUIT = new Suit("pink", "Pink", "粉红军备",
			TranslationRegistry.register("armor_suit.ego_equipment.pink.description",
					"The pink uniform holds many kinds of ammunition and puts its wearer at ease.",
					"粉红军服能收纳多种弹药，也能使人安心。"));

	static void init() {
	}

	class Suit implements IArmorSuit {
		private final DeferredItem<Item> item;
		private final EgoArmorSuitSpec spec;

		private Suit(String id, String english, String chinese, String descriptionKey) {
			var resistance = SuitCatalog.definition(id);
			var level = DangerLevel.valueOf(resistance.grade().name());
			var appearance = resistance.modeled() ? new EgoArmorSuitSpec.Appearance(
					Identifier.fromNamespaceAndPath("ego_equipment", "armor/" + id), Identifier.fromNamespaceAndPath("ego_equipment", "item/armor/" + id + "_chestplate")) : null;
			spec = new EgoArmorSuitSpec(level, Map.of(
					LcDamageType.PHYSICS, resistance.physics(), LcDamageType.SPIRIT, resistance.spirit(),
					LcDamageType.EROSION, resistance.erosion(), LcDamageType.THE_SOUL, resistance.soul()),
					DangerDamagePolicy.NEUTRAL, EgoArmorSuitSpec.EquipmentEffect.NONE, appearance, this);
			item = DeferredItem.createItem(Identifier.fromNamespaceAndPath("ego_equipment", id + "_suit"));
			if (SUITS.putIfAbsent(item.getId(), this) != null) {
				throw new IllegalStateException("Duplicate suit " + id);
			}
			TranslationRegistry.register(item.getId().toLanguageKey("item"), english, chinese);
		}

		public EgoArmorSuitSpec spec() {
			return spec;
		}

		public CurioAttributeModifiers resolveNativeModifiers(ItemStack stack) {
			var modifiers = CuriosDataComponents.getCurioAttributeModifiersOrEmpty(stack);
			return modifiers.modifiers().isEmpty() ? nativeModifiers(spec.dangerLevel()) : modifiers;
		}

		public DeferredItem<Item> item() {
			return item;
		}

		public CurioAttributeModifiers nativeModifiers(DangerLevel level) {
			return SuitCatalog.modifiers(item.getId().withSuffix("_bonus"), SuitCatalog.Grade.valueOf(level.name()));
		}

		@Override
		public boolean matches(LivingEntity entity) {
			return QueryActiveSuitEvent.matches(entity, item.getId());
		}
	}
}
