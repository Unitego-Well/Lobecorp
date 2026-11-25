package org.unitego.lobecorp.registry.world.item;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.registry.world.tag.EquipmentItemTags;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/// 旧 E.G.O 模板与自定义工厂的物品归属，用于类型标签及创造栏。
public enum EgoWeaponType {
	KNIFE(EquipmentItemTags.KNIFE, EgoWeaponItems.WRIST_CUTTER),
	HAMMER(EquipmentItemTags.HAMMER, EgoWeaponItems.REGRET, EgoWeaponItems.LANTERN, EgoWeaponItems.LOGGING, EgoWeaponItems.LAMP),
	FIST(EquipmentItemTags.FIST, EgoWeaponItems.SO_CUTE, EgoWeaponItems.BEAR_PAWS),
	SPEAR(EquipmentItemTags.SPEAR, EgoWeaponItems.HORN, EgoWeaponItems.FRAGMENTS_FROM_SOMEWHERE, EgoWeaponItems.FROST_SPLINTER,
			EgoWeaponItems.HARVEST, EgoWeaponItems.GREEN_STEM, EgoWeaponItems.SPORE, EgoWeaponItems.HEAVEN),
	MACE(EquipmentItemTags.MACE, EgoWeaponItems.PENITENCE, EgoWeaponItems.WINGBEAT, EgoWeaponItems.RED_EYES,
			EgoWeaponItems.STANDARD_TRAINING_EGO, EgoWeaponItems.CHRISTMAS, EgoWeaponItems.DIFFRACTION, EgoWeaponItems.DETONATING_BATON),
	AXE(EquipmentItemTags.AXE, EgoWeaponItems.SANGUINE_DESIRE),
	SWORDS(EquipmentItemTags.SWORDS, EgoWeaponItems.COMPREHENSION_TETH, EgoWeaponItems.COMPREHENSION_HE, EgoWeaponItems.RED_EYES_TACHI),
	CANNON(EquipmentItemTags.CANNON, EgoWeaponItems.FOURTH_MATCH_FLAME, EgoWeaponItems.HARMONY, EgoWeaponItems.EXUVIAE),
	PISTOL(EquipmentItemTags.PISTOL, EgoWeaponItems.SODA, EgoWeaponItems.SOLITUDE, EgoWeaponItems.BEAK,
			EgoWeaponItems.TODAY_IS_EXPRESSION, EgoWeaponItems.TOUGH),
	RIFLE(EquipmentItemTags.RIFLE, EgoWeaponItems.LAETITIA, EgoWeaponItems.HORNET),
	CROSSBOW(EquipmentItemTags.CROSSBOW, EgoWeaponItems.SCREAMING_WEDGE, EgoWeaponItems.FAINT_AROMA, EgoWeaponItems.HYPOCRISY),
	CUSTOM_MELEE(EquipmentItemTags.CUSTOM_MELEE, EgoWeaponItems.GRINDER_MK4, EgoWeaponItems.OUR_GALAXY,
			EgoWeaponItems.LIFE_FOR_A_DAREDEVIL, EgoWeaponItems.GAZE, EgoWeaponItems.PLEASURE, EgoWeaponItems.CRIMSON_SCAR,
			EgoWeaponItems.COBALT_SCAR, EgoWeaponItems.BLACK_SWAN, EgoWeaponItems.ECSTASY, EgoWeaponItems.THE_SWORD_SHARPENED_WITH_TEARS,
			EgoWeaponItems.DISCORD, EgoWeaponItems.MOONLIGHT, EgoWeaponItems.AMITA, EgoWeaponItems.MIMICRY, EgoWeaponItems.JUSTITIA,
			EgoWeaponItems.TWILIGHT, EgoWeaponItems.GOLD_RUSH, EgoWeaponItems.SMILE, EgoWeaponItems.CENSORED),
	CUSTOM_RANGED(EquipmentItemTags.CUSTOM_RANGED, EgoWeaponItems.ENGULFING_DREAM, EgoWeaponItems.CHERRY_BLOSSOMS,
			EgoWeaponItems.SYRINX, EgoWeaponItems.IN_THE_NAME_OF_LOVE_AND_HATE, EgoWeaponItems.SOLEMN_LAMENT_BLACK,
			EgoWeaponItems.SOLEMN_LAMENT_WHITE, EgoWeaponItems.MAGIC_BULLET, EgoWeaponItems.FEATHER_OF_HONOR,
			EgoWeaponItems.PARADISE_LOST, EgoWeaponItems.SOUND_OF_A_STAR, EgoWeaponItems.PINK, EgoWeaponItems.ADORATION);

	private final TagKey<Item> tag;
	private final List<DeferredItem<? extends Item>> items;

	@SafeVarargs
	EgoWeaponType(TagKey<Item> tag, DeferredItem<? extends Item>... items) {
		this.tag = tag;
		this.items = List.of(items);
	}

	public static Optional<EgoWeaponType> find(ItemStack stack) {
		var types = values();
		return Arrays.stream(types).filter(type -> stack.is(type.tag)).findFirst()
				.or(() -> Arrays.stream(types).filter(type -> type.items.stream().anyMatch(item -> stack.is(item.get()))).findFirst());
	}

	public TagKey<Item> tag() {
		return tag;
	}

	public List<DeferredItem<? extends Item>> items() {
		return items;
	}
}
