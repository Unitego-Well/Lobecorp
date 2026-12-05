package org.unitego.lobecorp.registry.world.containment;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems.Suit;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog.Kind;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.CatalogResearch;
import org.unitego.lobecorp.world.containment.ToolBehavior.Effect;
import org.unitego.lobecorp.world.containment.ToolBehavior.Mode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class AbnormalityCatalogEntries {
	public static final ResourceKey<AbnormalityDefinition> ONE_SIN =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id("one_sin_and_hundreds_of_good_deeds"));
	public static final ResourceKey<AbnormalityDefinition> HAPPY_TEDDY_BEAR =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id("happy_teddy_bear"));
	public static final ResourceKey<AbnormalityDefinition> PUNISHING_BIRD = key("punishing_bird");
	public static final ResourceKey<AbnormalityDefinition> BIG_BIRD = key("big_bird");
	public static final ResourceKey<AbnormalityDefinition> JUDGEMENT_BIRD = key("judgement_bird");
	public static final ResourceKey<AbnormalityDefinition> APOCALYPSE_BIRD = key("apocalypse_bird");
	public static final ResourceKey<AbnormalityDefinition> DREAM_OF_A_BLACK_SWAN = key("dream_of_a_black_swan");
	public static final ResourceKey<AbnormalityDefinition> PLAGUE_DOCTOR = key("plague_doctor");
	public static final ResourceKey<AbnormalityDefinition> WHITENIGHT = key("whitenight");

	private AbnormalityCatalogEntries() {
	}

	private static ResourceKey<AbnormalityDefinition> key(String path) {
		return ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(path));
	}

	public static JsonObject createJson() {
		var root = new JsonObject();
		root.addProperty("schema_version", 1);
		var builders = new ArrayList<EntryBuilder>(85);
		addFirstBatch(builders);
		addSecondBatch(builders);
		var entries = new JsonArray();
		for (var builder : builders) {
			entries.add(builder.toJson());
		}
		root.add("entries", entries);
		return root;
	}

	private static EntryBuilder entry(String id, String code, String source, String englishName, String chineseName,
	                                  DangerLevel dangerLevel, Kind kind) {
		return new EntryBuilder(id, code, source, englishName, chineseName, dangerLevel, kind);
	}

	private static void addFirstBatch(List<EntryBuilder> builders) {
		builders.add(entry("training_rabbits", "0-00-00", "in_repo_native", "Training Rabbits", "训练兔兔", DangerLevel.TETH, Kind.MANAGEMENT)
				.nativeEntity(AbnormalitieEntityTypes.TRAINING_RABBITS)
				.escapable(true)
				.preferences(0.65, 0.65, 0.65, 0.65)
				.work(2, 10)
				.retaliation(LcDamageType.PHYSICS, 1.0F)
				.gear(EgoWeaponItems.STANDARD_TRAINING_EGO, EgoArmorItems.STANDARD_TRAINING_EGO_SUIT, EgoCuriosItems.STANDARD_TRAINING_EGO));
		builders.add(entry("scorched_girl", "F-01-02", "wiki_catalog", "Scorched Girl", "焦化少女", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.BLAZE, 0.9F)
				.escapable(true)
				.preferences(0.45, 0.5, 0.3, 0.6)
				.work(2, 12, 12)
				.retaliation(LcDamageType.PHYSICS, 3.0F)
				.gear(EgoWeaponItems.FOURTH_MATCH_FLAME, EgoArmorItems.FOURTH_MATCH_FLAME_SUIT, EgoCuriosItems.FOURTH_MATCH_FLAME));
		builders.add(entry(ONE_SIN.identifier().getPath(), "O-03-03", "wiki_catalog", "One Sin and Hundreds of Good Deeds", "一罪与百善", DangerLevel.ZAYIN, Kind.MANAGEMENT)
				.standIn(EntityType.SKELETON, 1.0F)
				.preferences(0.5, 0.7, 0.85, 0.5)
				.work(0, 10, 8)
				.retaliation(LcDamageType.SPIRIT, 2.0F)
				.healWorker()
				.linkedIds(WHITENIGHT.identifier().getPath())
				.gear(EgoWeaponItems.PENITENCE, EgoArmorItems.PENITENCE_SUIT, EgoCuriosItems.PENITENCE));
		builders.add(entry("the_queen_of_hatred", "O-01-04", "in_repo_native", "The Queen Of Hatred", "憎恶皇后", DangerLevel.WAW, Kind.MANAGEMENT)
				.nativeEntity(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED)
				.escapable(true)
				.preferences(0.4, 0.5, 0.6, 0.35)
				.work(2, 20)
				.retaliation(LcDamageType.EROSION, 3.0F)
				.linkedIds("the_king_of_greed", "the_knight_of_despair")
				.gear(EgoWeaponItems.IN_THE_NAME_OF_LOVE_AND_HATE, EgoArmorItems.IN_THE_NAME_OF_LOVE_AND_HATE_SUIT, EgoCuriosItems.IN_THE_NAME_OF_LOVE_AND_HATE));
		builders.add(entry(HAPPY_TEDDY_BEAR.identifier().getPath(), "T-04-06", "wiki_catalog", "Happy Teddy Bear", "快乐泰迪", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.PANDA, 1.0F)
				.preferences(0.4, 0.55, 0.7, 0.35)
				.work(0, 15, 15)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.gear(EgoWeaponItems.BEAR_PAWS, EgoArmorItems.BEAR_PAWS_SUIT, EgoCuriosItems.BEAR_PAWS));
		builders.add(entry("the_red_shoes", "O-04-08", "wiki_catalog", "The Red Shoes", "红舞鞋", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.VINDICATOR, 0.9F)
				.preferences(0.55, 0.55, 0.35, 0.6)
				.work(1, 16, 16)
				.retaliation(LcDamageType.PHYSICS, 5.0F)
				.gear(EgoWeaponItems.SANGUINE_DESIRE, EgoArmorItems.SANGUINE_DESIRE_SUIT, EgoCuriosItems.SANGUINE_DESIRE));
		builders.add(entry("theresia", "T-09-09", "wiki_catalog", "Theresia", "特蕾西娅", DangerLevel.TETH, Kind.TOOL)
				.standIn(EntityType.ALLAY, 0.9F)
				.work(0, 10, 0)
				.retaliation(LcDamageType.SPIRIT, 2.0F)
				.tool(Mode.CHANNELLED, 600, "state.theresia", 2.0F));
		builders.add(entry("old_lady", "O-01-12", "wiki_catalog", "Old Lady", "老妇人", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.WITCH, 0.95F)
				.preferences(0.35, 0.65, 0.65, 0.35)
				.work(4, 14, 12)
				.retaliation(LcDamageType.SPIRIT, 2.0F)
				.gear(EgoWeaponItems.SOLITUDE, EgoArmorItems.SOLITUDE_SUIT, EgoCuriosItems.SOLITUDE));
		builders.add(entry("nameless_fetus", "O-01-15", "wiki_catalog", "Nameless Fetus", "无名怪婴", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.SLIME, 0.9F)
				.preferences(0.6, 0.4, 0.35, 0.45)
				.work(1, 18, 16)
				.retaliation(LcDamageType.PHYSICS, 5.0F)
				.gear(EgoWeaponItems.SYRINX, EgoArmorItems.SYRINX_SUIT, EgoCuriosItems.SYRINX));
		builders.add(entry("the_lady_facing_the_wall", "F-01-18", "wiki_catalog", "The Lady Facing the Wall", "面壁女", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.STRAY, 1.0F)
				.preferences(0.55, 0.55, 0.25, 0.6)
				.work(2, 14, 12)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.weapons(EgoWeaponItems.SCREAMING_WEDGE)
				.suit(EgoArmorItems.SCREAMING_WEDGE_SUIT));
		builders.add(entry("nothing_there", "O-06-20", "wiki_catalog", "Nothing There", "「一无所有」", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.RAVAGER, 1.1F)
				.escapable(true)
				.preferences(0.55, 0.3, 0.5, 0.25)
				.work(1, 33, 30)
				.retaliation(LcDamageType.PHYSICS, 8.0F)
				.gear(EgoWeaponItems.MIMICRY, EgoArmorItems.MIMICRY_SUIT, EgoCuriosItems.MIMICRY));
		builders.add(entry("one_point_seven_six_mhz", "T-06-27", "wiki_catalog", "1.76 MHz", "1.76兆赫", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.SHULKER, 0.9F)
				.preferences(0.25, 0.55, 0.3, 0.65)
				.work(4, 12, 12)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.suit(EgoArmorItems.NOISE_SUIT)
				.curios(EgoCuriosItems.NOISE));
		builders.add(entry("singing_machine", "O-05-30", "wiki_catalog", "Singing Machine", "歌唱机", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.BREEZE, 1.0F)
				.preferences(0.55, 0.5, 0.3, 0.55)
				.work(1, 18, 16)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.weapons(EgoWeaponItems.HARMONY)
				.curios(EgoCuriosItems.HARMONY));
		builders.add(entry("the_silent_orchestra", "T-01-31", "wiki_catalog", "The Silent Orchestra", "沉默乐团", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.EVOKER, 1.1F)
				.escapable(true)
				.preferences(0.35, 0.5, 0.4, 0.55)
				.work(2, 30, 30)
				.retaliation(LcDamageType.SPIRIT, 8.0F)
				.suit(EgoArmorItems.DA_CAPO_SUIT)
				.curios(EgoCuriosItems.DA_CAPO));
		builders.add(entry("warm_hearted_woodsman", "F-05-32", "wiki_catalog", "Warm-hearted Woodsman", "热心的樵夫", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.PILLAGER, 1.05F)
				.escapable(true)
				.preferences(0.5, 0.45, 0.6, 0.3)
				.work(1, 18, 16)
				.retaliation(LcDamageType.SPIRIT, 4.0F)
				.gear(EgoWeaponItems.LOGGING, EgoArmorItems.LOGGING_SUIT, EgoCuriosItems.LOGGING));
		builders.add(entry("the_snow_queen", "F-01-37", "wiki_catalog", "The Snow Queen", "冰雪女皇", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.STRAY, 1.1F)
				.preferences(0.35, 0.65, 0.45, 0.55)
				.work(0, 18, 16)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.gear(EgoWeaponItems.FROST_SPLINTER, EgoArmorItems.FROST_SPLINTER_SUIT, EgoCuriosItems.THOSE_WHO_KNOW_THE_CRUELTY_OF_WINTER_AND_THE_AROMA_OF_ROSES));
		builders.add(entry(BIG_BIRD.identifier().getPath(), "O-02-40", "wiki_catalog", "Big Bird", "大鸟", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.CHICKEN, 2.2F)
				.escapable(true)
				.preferences(0.6, 0.45, 0.65, 0.3)
				.work(5, 20, 20)
				.retaliation(LcDamageType.EROSION, 4.0F)
				.linkedIds(PUNISHING_BIRD.identifier().getPath(), JUDGEMENT_BIRD.identifier().getPath(), APOCALYPSE_BIRD.identifier().getPath())
				.gear(EgoWeaponItems.LAMP, EgoArmorItems.LAMP_SUIT, EgoCuriosItems.LAMP));
		builders.add(entry("all_around_helper", "T-05-41", "wiki_catalog", "All-Around Helper", "小帮手", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.CAVE_SPIDER, 1.0F)
				.escapable(true)
				.preferences(0.6, 0.65, 0.3, 0.5)
				.work(2, 16, 16)
				.retaliation(LcDamageType.PHYSICS, 4.0F)
				.gear(EgoWeaponItems.GRINDER_MK4, EgoArmorItems.GRINDER_MK4_SUIT, EgoCuriosItems.GRINDER_MK4));
		builders.add(entry("snow_whites_apple", "F-04-42", "wiki_catalog", "Snow White's Apple", "白雪公主的苹果", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.BOGGED, 1.05F)
				.escapable(true)
				.preferences(0.35, 0.55, 0.45, 0.55)
				.work(1, 20, 20)
				.retaliation(LcDamageType.EROSION, 4.0F)
				.gear(EgoWeaponItems.GREEN_STEM, EgoArmorItems.GREEN_STEM_SUIT, EgoCuriosItems.GREEN_STEM));
		builders.add(entry("spider_bud", "T-02-43", "wiki_catalog", "Spider Bud", "蜘蛛巢", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.SPIDER, 1.0F)
				.preferences(0.65, 0.55, 0.35, 0.5)
				.work(0, 14, 12)
				.retaliation(LcDamageType.PHYSICS, 3.0F)
				.weapons(EgoWeaponItems.RED_EYES, EgoWeaponItems.RED_EYES_TACHI)
				.suit(EgoArmorItems.RED_EYES_SUIT)
				.curios(EgoCuriosItems.RED_EYES));
		builders.add(entry("beauty_and_the_beast", "F-02-44", "wiki_catalog", "Beauty and the Beast", "美女和野兽", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.GOAT, 1.05F)
				.preferences(0.55, 0.6, 0.55, 0.35)
				.work(0, 12, 12)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.gear(EgoWeaponItems.HORN, EgoArmorItems.HORN_SUIT, EgoCuriosItems.HORN));
		builders.add(entry(PLAGUE_DOCTOR.identifier().getPath(), "O-01-45", "wiki_catalog", "Plague Doctor", "疫医", DangerLevel.ZAYIN, Kind.MANAGEMENT)
				.standIn(EntityType.PHANTOM, 1.0F)
				.preferences(0.45, 0.65, 0.75, 0.35)
				.work(1, 10, 10)
				.retaliation(LcDamageType.SPIRIT, 2.0F)
				.healWorker()
				.linkedIds(WHITENIGHT.identifier().getPath())
				.curios(EgoCuriosItems.BENEDICTION));
		builders.add(entry(WHITENIGHT.identifier().getPath(), "T-03-46", "wiki_catalog", "WhiteNight", "白夜", DangerLevel.ALEPH, Kind.BOSS)
				.parentId(PLAGUE_DOCTOR.identifier().getPath())
				.standIn(EntityType.WITHER, 1.1F)
				.escapable(true)
				.preferences(0.3, 0.5, 0.55, 0.25)
				.work(3, 35, 35)
				.retaliation(LcDamageType.THE_SOUL, 8.0F)
				.linkedIds(ONE_SIN.identifier().getPath())
				.gear(EgoWeaponItems.PARADISE_LOST, EgoArmorItems.PARADISE_LOST_SUIT, EgoCuriosItems.PARADISE_LOST));
		builders.add(entry("dont_touch_me", "O-05-47", "wiki_catalog", "Don't Touch Me", "别碰我", DangerLevel.ZAYIN, Kind.SPECIAL)
				.standIn(EntityType.CREEPER, 0.85F)
				.preferences(0.0, 0.0, 0.0, 0.0)
				.work(0, 1, 10)
				.retaliation(LcDamageType.THE_SOUL, 10.0F));
		builders.add(entry("rudolta_of_the_sleigh", "F-02-49", "wiki_catalog", "Rudolta of the Sleigh", "雪橇鲁道夫", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.CAMEL, 0.9F)
				.escapable(true)
				.preferences(0.55, 0.6, 0.35, 0.55)
				.work(2, 18, 16)
				.retaliation(LcDamageType.SPIRIT, 4.0F)
				.gear(EgoWeaponItems.CHRISTMAS, EgoArmorItems.CHRISTMAS_SUIT, EgoCuriosItems.CHRISTMAS));
		builders.add(entry("queen_bee", "T-04-50", "wiki_catalog", "Queen Bee", "蜂后", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.BEE, 1.6F)
				.preferences(0.5, 0.6, 0.3, 0.45)
				.work(1, 22, 20)
				.retaliation(LcDamageType.PHYSICS, 5.0F)
				.gear(EgoWeaponItems.HORNET, EgoArmorItems.HORNET_SUIT, EgoCuriosItems.HORNET));
		builders.add(entry("bloodbath", "T-05-51", "wiki_catalog", "Bloodbath", "血浴缸", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.DROWNED, 0.95F)
				.preferences(0.4, 0.55, 0.65, 0.3)
				.work(0, 14, 12)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.gear(EgoWeaponItems.WRIST_CUTTER, EgoArmorItems.WRIST_CUTTER_SUIT, EgoCuriosItems.WRIST_CUTTER));
		builders.add(entry("opened_can_of_wellcheers", "F-05-52", "wiki_catalog", "Opened Can of WellCheers", "韦尔奇乐牌汽水", DangerLevel.ZAYIN, Kind.MANAGEMENT)
				.standIn(EntityType.AXOLOTL, 1.1F)
				.preferences(0.7, 0.65, 0.5, 0.6)
				.work(0, 10, 8)
				.retaliation(LcDamageType.PHYSICS, 1.5F)
				.healWorker()
				.gear(EgoWeaponItems.SODA, EgoArmorItems.SODA_SUIT, EgoCuriosItems.SODA));
		builders.add(entry("alriune", "T-04-53", "wiki_catalog", "Alriune", "爱娜温", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.SNIFFER, 0.95F)
				.escapable(true)
				.preferences(0.35, 0.6, 0.6, 0.45)
				.work(1, 22, 20)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.gear(EgoWeaponItems.FAINT_AROMA, EgoArmorItems.FAINT_AROMA_SUIT, EgoCuriosItems.FAINT_AROMA));
		builders.add(entry("forsaken_murderer", "T-01-54", "wiki_catalog", "Forsaken Murderer", "被遗弃的杀人魔", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.VINDICATOR, 1.0F)
				.escapable(true)
				.preferences(0.6, 0.55, 0.45, 0.3)
				.work(1, 14, 12)
				.retaliation(LcDamageType.PHYSICS, 2.5F)
				.gear(EgoWeaponItems.REGRET, EgoArmorItems.REGRET_SUIT, EgoCuriosItems.REGRET));
		builders.add(entry("child_of_the_galaxy", "O-01-55", "wiki_catalog", "Child of the Galaxy", "银河之子", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.ALLAY, 1.0F)
				.preferences(0.55, 0.5, 0.7, 0.4)
				.work(5, 16, 16)
				.retaliation(LcDamageType.EROSION, 2.5F)
				.healWorker()
				.gear(EgoWeaponItems.OUR_GALAXY, EgoArmorItems.OUR_GALAXY_SUIT, EgoCuriosItems.OUR_GALAXY));
		builders.add(entry(PUNISHING_BIRD.identifier().getPath(), "O-02-56", "wiki_catalog", "Punishing Bird", "惩戒鸟", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.PARROT, 1.1F)
				.escapable(true)
				.preferences(0.55, 0.65, 0.5, 0.3)
				.work(4, 12, 12)
				.retaliation(LcDamageType.PHYSICS, 3.0F)
				.linkedIds(BIG_BIRD.identifier().getPath(), JUDGEMENT_BIRD.identifier().getPath(), APOCALYPSE_BIRD.identifier().getPath())
				.gear(EgoWeaponItems.BEAK, EgoArmorItems.BEAK_SUIT, EgoCuriosItems.BEAK));
		builders.add(entry("little_red_riding_hooded_mercenary", "F-01-57", "wiki_catalog", "Little Red Riding Hooded Mercenary", "小红帽雇佣兵", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.PILLAGER, 1.0F)
				.escapable(true)
				.preferences(0.6, 0.55, 0.35, 0.55)
				.work(3, 20, 20)
				.retaliation(LcDamageType.PHYSICS, 5.0F)
				.linkedIds("big_and_will_be_bad_wolf")
				.gear(EgoWeaponItems.CRIMSON_SCAR, EgoArmorItems.CRIMSON_SCAR_SUIT, EgoCuriosItems.CRIMSON_SCAR));
		builders.add(entry("big_and_will_be_bad_wolf", "F-02-58", "wiki_catalog", "Big and Will be Bad Wolf", "又大又可能很坏的狼", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.WOLF, 1.6F)
				.escapable(true)
				.preferences(0.65, 0.4, 0.55, 0.35)
				.work(2, 22, 20)
				.retaliation(LcDamageType.PHYSICS, 6.0F)
				.linkedIds("little_red_riding_hooded_mercenary")
				.weapons(EgoWeaponItems.COBALT_SCAR)
				.suit(EgoArmorItems.COBALT_SCAR_SUIT)
				.curios(EgoCuriosItems.COBALT_SCAR, EgoCuriosItems.SHEEP_IS_CLOTHING));
		builders.add(entry("fragment_of_the_universe", "O-03-60", "wiki_catalog", "Fragment of the Universe", "宇宙碎片", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.ENDERMITE, 1.6F)
				.escapable(true)
				.preferences(0.4, 0.6, 0.65, 0.45)
				.work(2, 12, 12)
				.retaliation(LcDamageType.EROSION, 2.0F)
				.gear(EgoWeaponItems.FRAGMENTS_FROM_SOMEWHERE, EgoArmorItems.FRAGMENTS_FROM_SOMEWHERE_SUIT, EgoCuriosItems.FRAGMENTS_FROM_SOMEWHERE));
		builders.add(entry("crumbling_armor", "O-05-61", "wiki_catalog", "Crumbling Armor", "破裂盔甲", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.SKELETON, 1.05F)
				.preferences(0.6, 0.5, 0.0, 0.7)
				.work(0, 12, 12)
				.retaliation(LcDamageType.PHYSICS, 3.0F)
				.weapons(EgoWeaponItems.LIFE_FOR_A_DAREDEVIL)
				.suit(EgoArmorItems.LIFE_FOR_A_DAREDEVIL_SUIT)
				.curios(
						EgoCuriosItems.INSPIRED_BRAVERY_BLUE,
						EgoCuriosItems.RECKLESS_FOOLISHNESS_BLUE,
						EgoCuriosItems.RECKLESS_FOOLISHNESS_ORANGE,
						EgoCuriosItems.RECKLESS_FOOLISHNESS_RED));
		builders.add(entry(JUDGEMENT_BIRD.identifier().getPath(), "O-02-62", "wiki_catalog", "Judgement Bird", "审判鸟", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.PHANTOM, 1.3F)
				.escapable(true)
				.preferences(0.45, 0.55, 0.45, 0.55)
				.work(2, 24, 22)
				.retaliation(LcDamageType.THE_SOUL, 6.0F)
				.linkedIds(BIG_BIRD.identifier().getPath(), PUNISHING_BIRD.identifier().getPath(), APOCALYPSE_BIRD.identifier().getPath())
				.gear(EgoWeaponItems.JUSTITIA, EgoArmorItems.JUSTITIA_SUIT, EgoCuriosItems.JUSTITIA));
		builders.add(entry(APOCALYPSE_BIRD.identifier().getPath(), "O-02-63", "wiki_catalog", "Apocalypse Bird", "终末鸟", DangerLevel.ALEPH, Kind.BOSS)
				.standIn(EntityType.WARDEN, 1.25F)
				.preferences(0.35, 0.35, 0.35, 0.35)
				.work(0, 12, 35)
				.retaliation(LcDamageType.EROSION, 2.0F)
				.linkedIds(BIG_BIRD.identifier().getPath(), PUNISHING_BIRD.identifier().getPath(), JUDGEMENT_BIRD.identifier().getPath())
				.gear(EgoWeaponItems.TWILIGHT, EgoArmorItems.TWILIGHT_SUIT, EgoCuriosItems.THROUGH_THE_DARK_TWILIGHT));
		builders.add(entry("the_king_of_greed", "O-01-64", "wiki_catalog", "The King of Greed", "贪婪女王", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.PIGLIN_BRUTE, 1.1F)
				.escapable(true)
				.preferences(0.6, 0.5, 0.55, 0.35)
				.work(1, 22, 20)
				.retaliation(LcDamageType.PHYSICS, 6.0F)
				.linkedIds("the_queen_of_hatred", "the_knight_of_despair")
				.gear(EgoWeaponItems.GOLD_RUSH, EgoArmorItems.GOLD_RUSH_SUIT, EgoCuriosItems.GOLD_RUSH));
		builders.add(entry("the_little_prince", "O-04-66", "wiki_catalog", "The Little Prince", "小王子", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.MOOSHROOM, 0.95F)
				.preferences(0.45, 0.65, 0.6, 0.35)
				.work(2, 24, 22)
				.retaliation(LcDamageType.EROSION, 3.5F)
				.gear(EgoWeaponItems.SPORE, EgoArmorItems.SPORE_SUIT, EgoCuriosItems.SPORE));
		builders.add(entry("laetitia", "O-01-67", "wiki_catalog", "Laetitia", "蕾蒂希娅", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.ALLAY, 1.05F)
				.preferences(0.55, 0.55, 0.7, 0.35)
				.work(0, 16, 16)
				.retaliation(LcDamageType.EROSION, 3.0F)
				.gear(EgoWeaponItems.LAETITIA, EgoArmorItems.LAETITIA_SUIT, EgoCuriosItems.LAETITIA));
		builders.add(entry("the_funeral_of_the_dead_butterflies", "T-01-68", "wiki_catalog", "The Funeral of the Dead Butterflies", "亡蝶葬仪", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.ENDERMAN, 0.95F)
				.escapable(true)
				.preferences(0.35, 0.6, 0.4, 0.65)
				.work(2, 16, 16)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.weapons(EgoWeaponItems.SOLEMN_LAMENT_BLACK, EgoWeaponItems.SOLEMN_LAMENT_WHITE)
				.suit(EgoArmorItems.SOLEMN_LAMENT_SUIT)
				.curios(EgoCuriosItems.SOLEMN_LAMENT));
		builders.add(entry("der_freischutz", "F-01-69", "wiki_catalog", "Der Freischütz", "魔弹射手", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.SKELETON, 1.1F)
				.preferences(0.5, 0.55, 0.35, 0.65)
				.work(3, 18, 16)
				.retaliation(LcDamageType.EROSION, 3.5F)
				.gear(EgoWeaponItems.MAGIC_BULLET, EgoArmorItems.MAGIC_BULLET_SUIT, EgoCuriosItems.MAGIC_BULLET));
	}

	private static void addSecondBatch(List<EntryBuilder> builders) {
		builders.add(entry(DREAM_OF_A_BLACK_SWAN.identifier().getPath(), "F-02-70", "wiki_catalog", "Dream of a Black Swan", "黑天鹅之梦", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.CHICKEN, 1.4F)
				.escapable(true)
				.preferences(0.4, 0.55, 0.55, 0.45)
				.work(5, 24, 22)
				.retaliation(LcDamageType.SPIRIT, 5.5F)
				.gear(EgoWeaponItems.BLACK_SWAN, EgoArmorItems.BLACK_SWAN_SUIT, EgoCuriosItems.BLACK_SWAN));
		builders.add(entry("the_dreaming_current", "T-02-71", "wiki_catalog", "The Dreaming Current", "梦中的洋流", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.DOLPHIN, 1.2F)
				.escapable(true)
				.preferences(0.55, 0.4, 0.6, 0.35)
				.work(2, 20, 20)
				.retaliation(LcDamageType.SPIRIT, 4.5F)
				.gear(EgoWeaponItems.ECSTASY, EgoArmorItems.ECSTASY_SUIT, EgoCuriosItems.ECSTASY));
		builders.add(entry("the_burrowing_heaven", "O-04-72", "wiki_catalog", "The Burrowing Heaven", "穿刺乐园", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.CREAKING, 1.1F)
				.escapable(true)
				.preferences(0.5, 0.6, 0.35, 0.55)
				.work(3, 24, 22)
				.retaliation(LcDamageType.EROSION, 4.5F)
				.gear(EgoWeaponItems.HEAVEN, EgoArmorItems.HEAVEN_SUIT, EgoCuriosItems.HEAVEN));
		builders.add(entry("the_knight_of_despair", "O-01-73", "wiki_catalog", "The Knight of Despair", "绝望骑士", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.VINDICATOR, 1.0F)
				.escapable(true)
				.preferences(0.45, 0.55, 0.6, 0.45)
				.work(0, 22, 20)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.linkedIds("the_queen_of_hatred", "the_king_of_greed")
				.gear(EgoWeaponItems.THE_SWORD_SHARPENED_WITH_TEARS, EgoArmorItems.THE_SWORD_SHARPENED_WITH_TEARS_SUIT, EgoCuriosItems.THE_SWORD_SHARPENED_WITH_TEARS));
		builders.add(entry("the_naked_nest", "O-02-74", "wiki_catalog", "The Naked Nest", "裸巢", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.SILVERFISH, 1.8F)
				.preferences(0.55, 0.5, 0.3, 0.55)
				.work(0, 22, 20)
				.retaliation(LcDamageType.PHYSICS, 6.0F)
				.gear(EgoWeaponItems.EXUVIAE, EgoArmorItems.EXUVIAE_SUIT, EgoCuriosItems.EXUVIAE));
		builders.add(entry("mountain_of_smiling_bodies", "T-01-75", "wiki_catalog", "Mountain of Smiling Bodies", "微笑的尸山", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.WARDEN, 1.1F)
				.escapable(true)
				.preferences(0.55, 0.45, 0.35, 0.5)
				.work(2, 30, 30)
				.retaliation(LcDamageType.EROSION, 7.0F)
				.gear(EgoWeaponItems.SMILE, EgoArmorItems.SMILE_SUIT, EgoCuriosItems.SMILE));
		builders.add(entry("schadenfreude", "O-05-76", "wiki_catalog", "Schadenfreude", "幸灾乐祸", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.ENDERMAN, 0.9F)
				.escapable(true)
				.preferences(0.45, 0.55, 0.35, 0.6)
				.work(2, 18, 16)
				.retaliation(LcDamageType.PHYSICS, 4.5F)
				.gear(EgoWeaponItems.GAZE, EgoArmorItems.GAZE_SUIT, EgoCuriosItems.GAZE));
		builders.add(entry("the_heart_of_aspiration", "T-09-77", "wiki_catalog", "The Heart of Aspiration", "渴望之心", DangerLevel.TETH, Kind.TOOL)
				.standIn(EntityType.MAGMA_CUBE, 0.85F)
				.work(0, 10, 0)
				.retaliation(LcDamageType.PHYSICS, 4.0F)
				.tool(Mode.BORROWED, 2400, "state.the_heart_of_aspiration", 4.0F));
		builders.add(entry("notes_from_a_crazed_researcher", "T-09-78", "wiki_catalog", "Notes from a Crazed Researcher", "癫狂研究员的笔记本", DangerLevel.HE, Kind.TOOL)
				.standIn(EntityType.VEX, 0.9F)
				.work(0, 15, 0)
				.retaliation(LcDamageType.PHYSICS, 8.0F)
				.tool(Mode.BORROWED, 2400, "state.notes_from_a_crazed_researcher", Effect.RESEARCH_NOTES));
		builders.add(entry("flesh_idol", "T-09-79", "wiki_catalog", "Flesh Idol", "血肉偶像", DangerLevel.WAW, Kind.TOOL)
				.standIn(EntityType.HUSK, 1.0F)
				.work(0, 20, 0)
				.retaliation(LcDamageType.THE_SOUL, 8.0F)
				.tool(Mode.CHANNELLED, 900, "state.flesh_idol", 6.0F));
		builders.add(entry("giant_tree_sap", "T-09-80", "wiki_catalog", "Giant Tree Sap", "巨树汁液", DangerLevel.HE, Kind.TOOL)
				.standIn(EntityType.SLIME, 0.8F)
				.work(0, 15, 0)
				.tool(Mode.INSTANT, 0, null, 6.0F));
		builders.add(entry("mirror_of_adjustment", "O-09-81", "wiki_catalog", "Mirror of Adjustment", "转性魔镜", DangerLevel.ZAYIN, Kind.TOOL)
				.standIn(EntityType.ALLAY, 0.95F)
				.work(0, 8, 0)
				.tool(Mode.INSTANT, 0, null, Effect.MIRROR_OF_ADJUSTMENT));
		builders.add(entry("shelter_from_the_27th_of_march", "T-09-82", "wiki_catalog", "Shelter from the 27th of March", "3月27日的避难所", DangerLevel.HE, Kind.TOOL)
				.standIn(EntityType.SHULKER, 1.0F)
				.work(0, 15, 0)
				.retaliation(LcDamageType.SPIRIT, 4.0F)
				.tool(Mode.CHANNELLED, 600, "state.shelter_from_the_27th_of_march", 4.0F));
		builders.add(entry("fairy_festival", "F-04-83", "wiki_catalog", "Fairy Festival", "精灵盛宴", DangerLevel.ZAYIN, Kind.MANAGEMENT)
				.standIn(EntityType.ALLAY, 0.85F)
				.preferences(0.65, 0.65, 0.55, 0.35)
				.work(0, 10, 8)
				.retaliation(LcDamageType.PHYSICS, 1.5F)
				.healWorker()
				.gear(EgoWeaponItems.WINGBEAT, EgoArmorItems.WINGBEAT_SUIT, EgoCuriosItems.WINGBEAT));
		builders.add(entry("meat_lantern", "O-04-84", "wiki_catalog", "Meat Lantern", "陆生鮟鱇", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.PUFFERFISH, 1.3F)
				.escapable(true)
				.preferences(0.55, 0.6, 0.55, 0.35)
				.work(1, 14, 12)
				.retaliation(LcDamageType.SPIRIT, 2.0F)
				.gear(EgoWeaponItems.LANTERN, EgoArmorItems.LANTERN_SUIT, EgoCuriosItems.LANTERN));
		builders.add(entry("we_can_change_anything", "T-09-85", "wiki_catalog", "We Can Change Anything", "我们可以改变一切", DangerLevel.ZAYIN, Kind.TOOL)
				.standIn(EntityType.SHULKER, 1.0F)
				.work(0, 8, 0)
				.retaliation(LcDamageType.PHYSICS, 10.0F)
				.tool(Mode.CHANNELLED, 600, "state.we_can_change_anything", Effect.WE_CAN_CHANGE_ANYTHING));
		builders.add(entry("express_train_to_hell", "T-09-86", "wiki_catalog", "Express Train to Hell", "黄泉列车", DangerLevel.WAW, Kind.TOOL)
				.standIn(EntityType.RAVAGER, 0.85F)
				.work(0, 20, 0)
				.tool(Mode.INSTANT, 0, null, 6.0F));
		builders.add(entry("scarecrow_searching_for_wisdom", "F-01-87", "wiki_catalog", "Scarecrow Searching for Wisdom", "索求智慧的稻草人", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.HUSK, 1.05F)
				.escapable(true)
				.preferences(0.4, 0.35, 0.55, 0.55)
				.work(1, 18, 16)
				.retaliation(LcDamageType.SPIRIT, 4.0F)
				.gear(EgoWeaponItems.HARVEST, EgoArmorItems.HARVEST_SUIT, EgoCuriosItems.HARVEST));
		builders.add(entry("dimensional_refraction_variant", "O-03-88", "wiki_catalog", "Dimensional Refraction Variant", "次元衍射变体", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.BREEZE, 1.1F)
				.escapable(true)
				.preferences(0.5, 0.55, 0.0, 0.6)
				.work(2, 22, 20)
				.retaliation(LcDamageType.SPIRIT, 5.5F)
				.weapons(EgoWeaponItems.DIFFRACTION)
				.curios(EgoCuriosItems.DIFFRACTION));
		builders.add(entry("censored", "O-03-89", "wiki_catalog", "CENSORED", "「CENSORED」", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.ELDER_GUARDIAN, 1.1F)
				.escapable(true)
				.preferences(0.5, 0.55, 0.25, 0.45)
				.work(2, 32, 32)
				.retaliation(LcDamageType.EROSION, 7.5F)
				.weapons(EgoWeaponItems.CENSORED)
				.curios(EgoCuriosItems.CENSORED));
		builders.add(entry("skin_prophecy", "T-09-90", "wiki_catalog", "Skin Prophecy", "人皮启示录", DangerLevel.TETH, Kind.TOOL)
				.standIn(EntityType.SHEEP, 0.85F)
				.work(0, 10, 0)
				.tool(Mode.INSTANT, 0, null, Effect.SKIN_PROPHECY));
		builders.add(entry("portrait_of_another_world", "O-09-91", "wiki_catalog", "Portrait of Another World", "异世的肖像", DangerLevel.HE, Kind.TOOL)
				.standIn(EntityType.ZOMBIE_VILLAGER, 0.95F)
				.work(0, 15, 0)
				.tool(Mode.INSTANT, 0, null, Effect.PORTRAIT_OF_ANOTHER_WORLD));
		builders.add(entry("todays_shy_look", "O-01-92", "wiki_catalog", "Today's Shy Look", "今天也很害羞", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.BOGGED, 0.95F)
				.preferences(0.5, 0.5, 0.55, 0.5)
				.work(0, 12, 12)
				.retaliation(LcDamageType.EROSION, 2.5F)
				.gear(EgoWeaponItems.TODAY_IS_EXPRESSION, EgoArmorItems.TODAY_IS_EXPRESSION_SUIT, EgoCuriosItems.TODAY_IS_EXPRESSION));
		builders.add(entry("blue_star", "O-03-93", "wiki_catalog", "Blue Star", "碧蓝新星", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.GHAST, 0.7F)
				.escapable(true)
				.preferences(0.35, 0.55, 0.55, 0.45)
				.work(2, 33, 32)
				.retaliation(LcDamageType.SPIRIT, 7.5F)
				.gear(EgoWeaponItems.SOUND_OF_A_STAR, EgoArmorItems.SOUND_OF_A_STAR_SUIT, EgoCuriosItems.SOUND_OF_A_STAR));
		builders.add(entry("you_must_be_happy", "T-09-94", "wiki_catalog", "You Must Be Happy", "你必须要幸福", DangerLevel.ZAYIN, Kind.TOOL)
				.standIn(EntityType.ARMADILLO, 1.0F)
				.work(0, 8, 0)
				.retaliation(LcDamageType.PHYSICS, 6.0F)
				.tool(Mode.CHANNELLED, 400, "state.you_must_be_happy", Effect.YOU_MUST_BE_HAPPY));
		builders.add(entry("luminous_bracelet", "O-09-95", "wiki_catalog", "Luminous Bracelet", "荧光手镯", DangerLevel.TETH, Kind.TOOL)
				.standIn(EntityType.GLOW_SQUID, 0.8F)
				.work(0, 10, 0)
				.retaliation(LcDamageType.PHYSICS, 5.0F)
				.tool(Mode.BORROWED, 1800, "state.luminous_bracelet", 4.0F));
		builders.add(entry("behavior_adjustment", "O-09-96", "wiki_catalog", "Behavior Adjustment", "行为矫正仪", DangerLevel.TETH, Kind.TOOL)
				.standIn(EntityType.VEX, 0.85F)
				.work(0, 10, 0)
				.retaliation(LcDamageType.SPIRIT, 4.0F)
				.tool(Mode.BORROWED, 2400, "state.behavior_adjustment", Effect.BEHAVIOR_ADJUSTMENT));
		builders.add(entry("old_faith_and_promise", "T-09-97", "wiki_catalog", "Old Faith and Promise", "古老的信念与承诺", DangerLevel.ZAYIN, Kind.TOOL)
				.standIn(EntityType.FROG, 1.1F)
				.work(0, 8, 0)
				.tool(Mode.INSTANT, 0, null, Effect.OLD_FAITH_AND_PROMISE));
		builders.add(entry("porccubus", "O-02-98", "wiki_catalog", "Porccubus", "棘刺公交", DangerLevel.HE, Kind.MANAGEMENT)
				.standIn(EntityType.SNIFFER, 0.85F)
				.escapable(true)
				.preferences(0.55, 0.45, 0.65, 0.35)
				.work(2, 18, 16)
				.retaliation(LcDamageType.EROSION, 3.0F)
				.gear(EgoWeaponItems.PLEASURE, EgoArmorItems.PLEASURE_SUIT, EgoCuriosItems.PLEASURE));
		builders.add(entry("void_dream", "T-02-99", "wiki_catalog", "Void Dream", "空虚之梦", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.SHEEP, 1.05F)
				.escapable(true)
				.preferences(0.5, 0.6, 0.65, 0.35)
				.work(2, 14, 12)
				.retaliation(LcDamageType.EROSION, 2.0F)
				.gear(EgoWeaponItems.ENGULFING_DREAM, EgoArmorItems.ENGULFING_DREAM_SUIT, EgoCuriosItems.ENGULFING_DREAM));
		builders.add(entry("grave_of_cherry_blossoms", "O-04-100", "wiki_catalog", "Grave of Cherry Blossoms", "樱下墓", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.BEE, 1.1F)
				.preferences(0.45, 0.6, 0.65, 0.3)
				.work(3, 12, 12)
				.retaliation(LcDamageType.SPIRIT, 3.0F)
				.healWorker()
				.gear(EgoWeaponItems.CHERRY_BLOSSOMS, EgoArmorItems.CHERRY_BLOSSOMS_SUIT, EgoCuriosItems.CHERRY_BLOSSOMS));
		builders.add(entry("the_firebird", "O-02-101", "wiki_catalog", "The Firebird", "炎雀", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.BLAZE, 1.15F)
				.escapable(true)
				.preferences(0.55, 0.6, 0.35, 0.5)
				.work(3, 24, 22)
				.retaliation(LcDamageType.PHYSICS, 3.5F)
				.gear(EgoWeaponItems.FEATHER_OF_HONOR, EgoArmorItems.FEATHER_OF_HONOR_SUIT, EgoCuriosItems.FEATHER_OF_HONOR));
		builders.add(entry("yin", "O-05-102", "wiki_catalog", "Yin", "阴", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.COD, 1.4F)
				.escapable(true)
				.preferences(0.5, 0.6, 0.35, 0.55)
				.work(2, 20, 20)
				.retaliation(LcDamageType.EROSION, 5.0F)
				.linkedIds("yang")
				.gear(EgoWeaponItems.DISCORD, EgoArmorItems.DISCORD_SUIT, EgoCuriosItems.DISCORD));
		builders.add(entry("yang", "O-07-103", "wiki_catalog", "Yang", "阳", DangerLevel.WAW, Kind.TOOL)
				.standIn(EntityType.TROPICAL_FISH, 1.4F)
				.work(0, 20, 0)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.linkedIds("yin")
				.tool(Mode.BORROWED, 1800, "state.yang", 5.0F));
		builders.add(entry("backward_clock", "D-09-104", "wiki_backer", "Backward Clock", "回溯之钟", DangerLevel.WAW, Kind.TOOL)
				.standIn(EntityType.STRIDER, 0.9F)
				.work(0, 20, 0)
				.tool(Mode.INSTANT, 0, null, Effect.BACKWARD_CLOCK));
		builders.add(entry("il_pianto_della_luna", "D-01-105", "wiki_backer", "Il Pianto della Luna", "月光女神", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.SKELETON_HORSE, 0.95F)
				.escapable(true)
				.preferences(0.4, 0.6, 0.6, 0.5)
				.work(3, 20, 20)
				.retaliation(LcDamageType.SPIRIT, 6.0F)
				.gear(EgoWeaponItems.MOONLIGHT, EgoArmorItems.MOONLIGHT_SUIT, EgoCuriosItems.MOONLIGHT));
		builders.add(entry("army_in_black", "D-01-106", "wiki_backer", "Army in Black", "深黯「军团」", DangerLevel.ZAYIN, Kind.MANAGEMENT)
				.disguise("Army in Pink", "粉红军团")
				.standIn(EntityType.VINDICATOR, 1.05F)
				.escapable(true)
				.preferences(0.35, 0.55, 0.6, 0.55)
				.work(3, 30, 30)
				.retaliation(LcDamageType.SPIRIT, 8.0F)
				.gear(EgoWeaponItems.PINK, EgoArmorItems.PINK_SUIT, EgoCuriosItems.PINK));
		builders.add(entry("ppodae", "D-02-107", "wiki_backer", "Ppodae", "波迪", DangerLevel.TETH, Kind.MANAGEMENT)
				.standIn(EntityType.WOLF, 0.9F)
				.escapable(true)
				.preferences(0.7, 0.35, 0.5, 0.45)
				.work(2, 12, 12)
				.retaliation(LcDamageType.PHYSICS, 2.5F)
				.gear(EgoWeaponItems.SO_CUTE, EgoArmorItems.SO_CUTE_SUIT, EgoCuriosItems.SO_CUTE));
		builders.add(entry("parasite_tree", "D-04-108", "wiki_backer", "Parasite Tree", "寄生树", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.CREAKING, 1.0F)
				.preferences(0.35, 0.55, 0.65, 0.35)
				.work(1, 24, 22)
				.retaliation(LcDamageType.SPIRIT, 5.5F)
				.healWorker()
				.gear(EgoWeaponItems.HYPOCRISY, EgoArmorItems.HYPOCRISY_SUIT, EgoCuriosItems.HYPOCRISY));
		builders.add(entry("melting_love", "D-03-109", "wiki_backer", "Melting Love", "溶解之爱", DangerLevel.ALEPH, Kind.MANAGEMENT)
				.standIn(EntityType.SLIME, 1.3F)
				.escapable(true)
				.preferences(0.45, 0.35, 0.6, 0.5)
				.work(3, 32, 32)
				.retaliation(LcDamageType.EROSION, 7.0F)
				.gear(EgoWeaponItems.ADORATION, EgoArmorItems.ADORATION_SUIT, EgoCuriosItems.ADORATION));
		builders.add(entry("clouded_monk", "D-01-110", "wiki_backer", "Clouded Monk", "风云法师", DangerLevel.WAW, Kind.MANAGEMENT)
				.standIn(EntityType.ZOMBIFIED_PIGLIN, 1.05F)
				.escapable(true)
				.preferences(0.4, 0.6, 0.35, 0.55)
				.work(3, 22, 20)
				.retaliation(LcDamageType.SPIRIT, 5.0F)
				.gear(EgoWeaponItems.AMITA, EgoArmorItems.AMITA_SUIT, EgoCuriosItems.AMITA));
		builders.add(entry("youre_bald", "Bald-is-awesome!", "wiki_catalog", "You're Bald...", "你是个秃子...", DangerLevel.ZAYIN, Kind.SPECIAL)
				.standIn(EntityType.ZOMBIE, 0.95F)
				.preferences(0.55, 0.55, 0.55, 0.55)
				.work(0, 6, 6)
				.retaliation(LcDamageType.EROSION, 1.5F)
				.gear(EgoWeaponItems.TOUGH, EgoArmorItems.TOUGH_SUIT, EgoCuriosItems.TOUGH));
	}

	private static final class EntryBuilder {
		private final String id;
		private final @Nullable String code;
		private @Nullable String parentId;
		private final String source;
		private final String englishName;
		private final String chineseName;
		private @Nullable String disguiseEnglish;
		private @Nullable String disguiseChinese;
		private final DangerLevel dangerLevel;
		private final Kind kind;
		private @Nullable DeferredHolder<EntityType<?>, ?> nativeEntity;
		private @Nullable EntityType<?> standInType;
		private float standInScale = 1.0F;
		private boolean escapable;
		private boolean hasPreferences;
		private double instinct;
		private double insight;
		private double attachment;
		private double repression;
		private int boxes = 1;
		private int counter;
		private @Nullable Long revealPoints;
		private final Map<LcDamageType, Float> retaliation = new EnumMap<>(LcDamageType.class);
		private final List<String> traits = new ArrayList<>();
		private final List<String> linkedIds = new ArrayList<>();
		private @Nullable Mode toolMode;
		private long durationTicks;
		private @Nullable String stateTagPath;
		private float toolHeal;
		private Effect toolEffect = Effect.NONE;
		private boolean hasEquipment;
		private final List<DeferredItem<? extends Item>> weapons = new ArrayList<>();
		private @Nullable Suit armorSuit;
		private final List<DeferredItem<? extends Item>> curios = new ArrayList<>();

		private EntryBuilder(String id, @Nullable String code, String source, String englishName, String chineseName,
		                     DangerLevel dangerLevel, Kind kind) {
			this.id = Objects.requireNonNull(id, "id");
			this.code = code;
			this.source = Objects.requireNonNull(source, "source");
			this.englishName = Objects.requireNonNull(englishName, "englishName");
			this.chineseName = Objects.requireNonNull(chineseName, "chineseName");
			this.dangerLevel = Objects.requireNonNull(dangerLevel, "dangerLevel");
			this.kind = Objects.requireNonNull(kind, "kind");
		}

		private EntryBuilder parentId(String parentId) {
			this.parentId = Objects.requireNonNull(parentId, "parentId");
			return this;
		}

		private EntryBuilder disguise(String english, String chinese) {
			this.disguiseEnglish = Objects.requireNonNull(english, "english");
			this.disguiseChinese = Objects.requireNonNull(chinese, "chinese");
			return this;
		}

		private EntryBuilder nativeEntity(DeferredHolder<EntityType<?>, ?> holder) {
			this.nativeEntity = Objects.requireNonNull(holder, "holder");
			return this;
		}

		private EntryBuilder standIn(EntityType<?> entityType, float scale) {
			Objects.requireNonNull(entityType, "entityType");
			if (entityType.getCategory() == MobCategory.MISC) {
				throw new IllegalArgumentException("Stand-in entity cannot be MISC: " + BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
			}
			this.standInType = entityType;
			this.standInScale = scale;
			return this;
		}

		private EntryBuilder escapable(boolean value) {
			this.escapable = value;
			return this;
		}

		private EntryBuilder preferences(double instinct, double insight, double attachment, double repression) {
			this.hasPreferences = true;
			this.instinct = instinct;
			this.insight = insight;
			this.attachment = attachment;
			this.repression = repression;
			return this;
		}

		private EntryBuilder work(int counter, int boxes) {
			this.counter = counter;
			this.boxes = boxes;
			return this;
		}

		private EntryBuilder work(int counter, int boxes, long revealPoints) {
			this.counter = counter;
			this.boxes = boxes;
			this.revealPoints = revealPoints;
			return this;
		}

		private EntryBuilder retaliation(LcDamageType damageType, float amount) {
			this.retaliation.put(Objects.requireNonNull(damageType, "damageType"), amount);
			return this;
		}

		private EntryBuilder healWorker() {
			this.traits.add("heal_worker");
			return this;
		}

		private EntryBuilder linkedIds(String... targetIds) {
			Collections.addAll(this.linkedIds, targetIds);
			return this;
		}

		private EntryBuilder tool(Mode mode, long durationTicks, @Nullable String stateTagPath, float heal) {
			this.toolMode = Objects.requireNonNull(mode, "mode");
			this.durationTicks = durationTicks;
			this.stateTagPath = stateTagPath;
			this.toolHeal = heal;
			return this;
		}

		private EntryBuilder tool(Mode mode, long durationTicks, @Nullable String stateTagPath, Effect effect) {
			this.toolEffect = Objects.requireNonNull(effect);
			return tool(mode, durationTicks, stateTagPath, 0.0F);
		}

		@SafeVarargs
		private final EntryBuilder weapons(DeferredItem<? extends Item>... items) {
			this.hasEquipment = true;
			Collections.addAll(this.weapons, items);
			return this;
		}

		private EntryBuilder suit(Suit suit) {
			this.hasEquipment = true;
			this.armorSuit = Objects.requireNonNull(suit, "suit");
			return this;
		}

		@SafeVarargs
		private final EntryBuilder curios(DeferredItem<? extends Item>... items) {
			this.hasEquipment = true;
			Collections.addAll(this.curios, items);
			return this;
		}

		private EntryBuilder gear(DeferredItem<? extends Item> weapon, Suit suit, DeferredItem<? extends Item> curio) {
			return weapons(weapon).suit(suit).curios(curio);
		}

		private JsonObject toJson() {
			var entry = new JsonObject();
			entry.addProperty("id", id);
			if (code != null) {
				entry.addProperty("code", code);
			}
			if (parentId != null) {
				entry.addProperty("parent_id", parentId);
			}
			entry.addProperty("source", source);
			var names = new JsonObject();
			names.addProperty("en_us", englishName);
			names.addProperty("zh_cn", chineseName);
			if (disguiseEnglish != null && disguiseChinese != null) {
				var disguise = new JsonObject();
				disguise.addProperty("en_us", disguiseEnglish);
				disguise.addProperty("zh_cn", disguiseChinese);
				names.add("disguise", disguise);
			}
			entry.add("names", names);
			entry.addProperty("danger_level", dangerLevel.name());
			entry.addProperty("kind", kind.name());
			if (nativeEntity != null) {
				entry.addProperty("native_entity", nativeEntity.getId().toString());
			}
			if (standInType != null) {
				var standIn = new JsonObject();
				standIn.addProperty("entity_type", BuiltInRegistries.ENTITY_TYPE.getKey(standInType).toString());
				standIn.addProperty("scale", standInScale);
				entry.add("stand_in", standIn);
			}
			entry.addProperty("escapable", kind != Kind.TOOL && escapable);
			if (kind == Kind.TOOL) {
				entry.addProperty("wild_eligible", false);
			}
			var work = new JsonObject();
			if (hasPreferences) {
				var preferences = new JsonObject();
				preferences.addProperty("instinct", instinct);
				preferences.addProperty("insight", insight);
				preferences.addProperty("attachment", attachment);
				preferences.addProperty("repression", repression);
				work.add("preferences", preferences);
			}
			work.addProperty("counter", counter);
			work.addProperty("boxes", boxes);
			if (kind == Kind.TOOL) {
				work.addProperty("reveal_points", 0);
			} else if (revealPoints != null) {
				work.addProperty("reveal_points", revealPoints);
			}
			if (!retaliation.isEmpty()) {
				var retaliationJson = new JsonObject();
				for (var damageEntry : retaliation.entrySet()) {
					addAmount(retaliationJson, damageEntry.getKey().name().toLowerCase(Locale.ROOT), damageEntry.getValue());
				}
				work.add("retaliation", retaliationJson);
			}
			entry.add("work", work);
			if (!traits.isEmpty()) {
				var traitsJson = new JsonArray();
				for (var traitId : traits) {
					traitsJson.add(traitId);
				}
				entry.add("traits", traitsJson);
			}
			if (!linkedIds.isEmpty()) {
				var linkedJson = new JsonArray();
				for (var linkedId : linkedIds) {
					linkedJson.add(linkedId);
				}
				entry.add("linked_ids", linkedJson);
			}
			if (toolMode != null) {
				var tool = new JsonObject();
				tool.addProperty("mode", toolMode.name());
				tool.addProperty("duration_ticks", durationTicks);
				if (stateTagPath != null) {
					tool.addProperty("state_tag", Lobecorp.id(stateTagPath).toString());
				}
				if (toolHeal > 0.0F) {
					addAmount(tool, "heal", toolHeal);
				}
				if (toolEffect != Effect.NONE) {
					tool.addProperty("effect", toolEffect.name());
				}
				entry.add("tool", tool);
			}
			if (hasEquipment) {
				var equipment = new JsonObject();
				var weaponsJson = new JsonArray();
				for (var weapon : weapons) {
					weaponsJson.add(weapon.getId().toString());
				}
				var armorPiecesJson = new JsonArray();
				if (armorSuit != null) {
					armorPiecesJson.add(armorSuit.chestplate().getId().toString());
					armorPiecesJson.add(armorSuit.leggings().getId().toString());
					armorPiecesJson.add(armorSuit.boots().getId().toString());
				}
				var armorSuitsJson = new JsonArray();
				var curiosJson = new JsonArray();
				for (var curio : curios) {
					curiosJson.add(curio.getId().toString());
				}
				equipment.add("weapons", weaponsJson);
				equipment.add("armor_pieces", armorPiecesJson);
				equipment.add("armor_suits", armorSuitsJson);
				equipment.add("curios", curiosJson);
				entry.add("equipment", equipment);
			}
			List<Identifier> armor = armorSuit == null ? List.of()
					: List.of(armorSuit.chestplate().getId(), armorSuit.leggings().getId(), armorSuit.boots().getId());
			CatalogResearch.write(entry, id, kind, dangerLevel, boxes, revealPoints == null ? 1 : revealPoints,
					armor, weapons.stream().map(DeferredItem::getId).toList());
			return entry;
		}

		private static void addAmount(JsonObject target, String key, float amount) {
			if (amount == (int) amount) {
				target.addProperty(key, (int) amount);
			} else {
				target.addProperty(key, amount);
			}
		}
	}
}
