package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public interface EquipmentItemTags {
	TagKey<Item> EGO = create("ego");
	TagKey<Item> EGO_ARMOUR = create("ego/armour");
	TagKey<Item> EGO_WEAPON = create("ego/weapon");
	TagKey<Item> EGO_TOOL = create("ego/tool");
	TagKey<Item> MELEE = create("weapon_type/melee");
	TagKey<Item> REMOTE = create("weapon_type/remote");
	TagKey<Item> GUN = create("weapon_type/gun");
	TagKey<Item> SPECIAL = create("weapon_type/special");
	TagKey<Item> KNIFE = create("weapon_type/knife");
	TagKey<Item> HAMMER = create("weapon_type/hammer");
	TagKey<Item> FIST = create("weapon_type/fist");
	TagKey<Item> SPEAR = create("weapon_type/spear");
	TagKey<Item> MACE = create("weapon_type/mace");
	TagKey<Item> AXE = create("weapon_type/axe");
	TagKey<Item> SWORDS = create("weapon_type/swords");
	TagKey<Item> CANNON = create("weapon_type/cannon");
	TagKey<Item> PISTOL = create("weapon_type/pistol");
	TagKey<Item> RIFLE = create("weapon_type/rifle");
	TagKey<Item> CROSSBOW = create("weapon_type/crossbow");
	TagKey<Item> CUSTOM_MELEE = create("weapon_type/custom_melee");
	TagKey<Item> CUSTOM_RANGED = create("weapon_type/custom_ranged");

	private static TagKey<Item> create(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("ego_equipment", path));
	}
}
