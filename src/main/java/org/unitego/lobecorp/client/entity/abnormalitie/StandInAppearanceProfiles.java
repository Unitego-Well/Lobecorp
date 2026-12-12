package org.unitego.lobecorp.client.entity.abnormalitie;

import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.world.containment.StandInAppearance;

class StandInAppearanceProfiles {
	static Profile get(StandInAppearance appearance) {
		return switch (appearance) {
			case GENERIC -> new Profile(EntityType.PIG, 1F);
			case SPRITE -> new Profile(EntityType.ALLAY, .95F);
			case ARMORED_CRITTER -> new Profile(EntityType.ARMADILLO, 1F);
			case GILLED_AMPHIBIAN -> new Profile(EntityType.AXOLOTL, 1.1F);
			case BUZZER -> new Profile(EntityType.BEE, 1.25F);
			case EMBER -> new Profile(EntityType.BLAZE, 1F);
			case BOG_ARCHER -> new Profile(EntityType.BOGGED, 1F);
			case WIND_WISP -> new Profile(EntityType.BREEZE, 1F);
			case HUMPBACK -> new Profile(EntityType.CAMEL, .9F);
			case CAVE_CRAWLER -> new Profile(EntityType.CAVE_SPIDER, 1F);
			case POULTRY -> new Profile(EntityType.CHICKEN, 1.8F);
			case RIVER_FISH -> new Profile(EntityType.COD, 1.4F);
			case WOODEN_SENTINEL -> new Profile(EntityType.CREAKING, 1F);
			case FOUR_LEGGED_STALKER -> new Profile(EntityType.CREEPER, .85F);
			case MARINE_SWIMMER -> new Profile(EntityType.DOLPHIN, 1.2F);
			case WATERLOGGED_WALKER -> new Profile(EntityType.DROWNED, .95F);
			case SPIKED_SENTINEL -> new Profile(EntityType.ELDER_GUARDIAN, 1.1F);
			case TALL_WALKER -> new Profile(EntityType.ENDERMAN, .95F);
			case VOID_CRAWLER -> new Profile(EntityType.ENDERMITE, 1.6F);
			case SUMMONER -> new Profile(EntityType.EVOKER, 1.1F);
			case HOPPING_AMPHIBIAN -> new Profile(EntityType.FROG, 1.1F);
			case FLOATING_GHOST -> new Profile(EntityType.GHAST, .7F);
			case GLOWING_SWIMMER -> new Profile(EntityType.GLOW_SQUID, .8F);
			case HORNED_GRAZER -> new Profile(EntityType.GOAT, 1.05F);
			case DESERT_WALKER -> new Profile(EntityType.HUSK, 1F);
			case LAVA_CUBE -> new Profile(EntityType.MAGMA_CUBE, .85F);
			case FUNGAL_GRAZER -> new Profile(EntityType.MOOSHROOM, .95F);
			case BEAR -> new Profile(EntityType.PANDA, 1F);
			case PERCHING_BIRD -> new Profile(EntityType.PARROT, 1.1F);
			case NIGHT_FLIER -> new Profile(EntityType.PHANTOM, 1F);
			case TUSKED_GUARD -> new Profile(EntityType.PIGLIN_BRUTE, 1.1F);
			case CROSSBOW_GUARD -> new Profile(EntityType.PILLAGER, 1F);
			case PUFFED_FISH -> new Profile(EntityType.PUFFERFISH, 1.3F);
			case ARMORED_BEAST -> new Profile(EntityType.RAVAGER, 1F);
			case WOOLLY_GRAZER -> new Profile(EntityType.SHEEP, 1F);
			case SHELL -> new Profile(EntityType.SHULKER, 1F);
			case STONE_CRAWLER -> new Profile(EntityType.SILVERFISH, 1.8F);
			case BONE_ARCHER -> new Profile(EntityType.SKELETON, 1F);
			case BONE_MOUNT -> new Profile(EntityType.SKELETON_HORSE, .95F);
			case GEL_CUBE -> new Profile(EntityType.SLIME, .9F);
			case LONG_SNOUT -> new Profile(EntityType.SNIFFER, .9F);
			case GROUND_CRAWLER -> new Profile(EntityType.SPIDER, 1F);
			case FROST_ARCHER -> new Profile(EntityType.STRAY, 1F);
			case LAVA_WALKER -> new Profile(EntityType.STRIDER, .9F);
			case REEF_FISH -> new Profile(EntityType.TROPICAL_FISH, 1.4F);
			case WINGED_GHOST -> new Profile(EntityType.VEX, .9F);
			case AXE_GUARD -> new Profile(EntityType.VINDICATOR, 1F);
			case DEEP_SENTINEL -> new Profile(EntityType.WARDEN, 1.1F);
			case HERBALIST -> new Profile(EntityType.WITCH, .95F);
			case THREE_HEADED_GHOST -> new Profile(EntityType.WITHER, 1.1F);
			case CANINE -> new Profile(EntityType.WOLF, 1F);
			case UNDEAD_WALKER -> new Profile(EntityType.ZOMBIE, .95F);
			case UNDEAD_TOWNSFOLK -> new Profile(EntityType.ZOMBIE_VILLAGER, .95F);
			case UNDEAD_TUSKED -> new Profile(EntityType.ZOMBIFIED_PIGLIN, 1.05F);
		};
	}

	record Profile(EntityType<?> proxyType, float scale) {
	}
}
