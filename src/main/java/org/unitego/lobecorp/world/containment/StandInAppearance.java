package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.HashMap;
import java.util.Map;

/// 可公开的轮廓分类，沿用旧目录中的原版外观标签作为兼容输入。
public enum StandInAppearance {
	GENERIC("generic", "pig"),
	SPRITE("sprite", "allay"),
	ARMORED_CRITTER("armored_critter", "armadillo"),
	GILLED_AMPHIBIAN("gilled_amphibian", "axolotl"),
	BUZZER("buzzer", "bee"),
	EMBER("ember", "blaze"),
	BOG_ARCHER("bog_archer", "bogged"),
	WIND_WISP("wind_wisp", "breeze"),
	HUMPBACK("humpback", "camel"),
	CAVE_CRAWLER("cave_crawler", "cave_spider"),
	POULTRY("poultry", "chicken"),
	RIVER_FISH("river_fish", "cod"),
	WOODEN_SENTINEL("wooden_sentinel", "creaking"),
	FOUR_LEGGED_STALKER("four_legged_stalker", "creeper"),
	MARINE_SWIMMER("marine_swimmer", "dolphin"),
	WATERLOGGED_WALKER("waterlogged_walker", "drowned"),
	SPIKED_SENTINEL("spiked_sentinel", "elder_guardian"),
	TALL_WALKER("tall_walker", "enderman"),
	VOID_CRAWLER("void_crawler", "endermite"),
	SUMMONER("summoner", "evoker"),
	HOPPING_AMPHIBIAN("hopping_amphibian", "frog"),
	FLOATING_GHOST("floating_ghost", "ghast"),
	GLOWING_SWIMMER("glowing_swimmer", "glow_squid"),
	HORNED_GRAZER("horned_grazer", "goat"),
	DESERT_WALKER("desert_walker", "husk"),
	LAVA_CUBE("lava_cube", "magma_cube"),
	FUNGAL_GRAZER("fungal_grazer", "mooshroom"),
	BEAR("bear", "panda"),
	PERCHING_BIRD("perching_bird", "parrot"),
	NIGHT_FLIER("night_flier", "phantom"),
	TUSKED_GUARD("tusked_guard", "piglin_brute"),
	CROSSBOW_GUARD("crossbow_guard", "pillager"),
	PUFFED_FISH("puffed_fish", "pufferfish"),
	ARMORED_BEAST("armored_beast", "ravager"),
	WOOLLY_GRAZER("woolly_grazer", "sheep"),
	SHELL("shell", "shulker"),
	STONE_CRAWLER("stone_crawler", "silverfish"),
	BONE_ARCHER("bone_archer", "skeleton"),
	BONE_MOUNT("bone_mount", "skeleton_horse"),
	GEL_CUBE("gel_cube", "slime"),
	LONG_SNOUT("long_snout", "sniffer"),
	GROUND_CRAWLER("ground_crawler", "spider"),
	FROST_ARCHER("frost_archer", "stray"),
	LAVA_WALKER("lava_walker", "strider"),
	REEF_FISH("reef_fish", "tropical_fish"),
	WINGED_GHOST("winged_ghost", "vex"),
	AXE_GUARD("axe_guard", "vindicator"),
	DEEP_SENTINEL("deep_sentinel", "warden"),
	HERBALIST("herbalist", "witch"),
	THREE_HEADED_GHOST("three_headed_ghost", "wither"),
	CANINE("canine", "wolf"),
	UNDEAD_WALKER("undead_walker", "zombie"),
	UNDEAD_TOWNSFOLK("undead_townsfolk", "zombie_villager"),
	UNDEAD_TUSKED("undead_tusked", "zombified_piglin");

	private static final Map<Identifier, StandInAppearance> LEGACY_APPEARANCES = new HashMap<>();
	private static final Map<Identifier, StandInAppearance> PUBLIC_APPEARANCES = new HashMap<>();

	static {
		for (var appearance : values()) {
			LEGACY_APPEARANCES.put(appearance.legacyKey, appearance);
			PUBLIC_APPEARANCES.put(appearance.key, appearance);
		}
	}

	private final Identifier key;
	private final Identifier legacyKey;

	StandInAppearance(String path, String legacyPath) {
		key = Lobecorp.id("stand_in/" + path);
		legacyKey = Identifier.withDefaultNamespace(legacyPath);
	}

	public Identifier key() {
		return key;
	}

	public static StandInAppearance fromLegacyAppearance(Identifier key) {
		return LEGACY_APPEARANCES.getOrDefault(key, GENERIC);
	}

	public static StandInAppearance fromPublicKey(Identifier key) {
		return PUBLIC_APPEARANCES.getOrDefault(key, GENERIC);
	}
}
