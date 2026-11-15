package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.Lobecorp;

public interface EquipmentItemTags {
	TagKey<Item> EGO = create("ego");
	TagKey<Item> EGO_ARMOUR = create("ego/armour");
	TagKey<Item> EGO_WEAPON = create("ego/weapon");
	TagKey<Item> EGO_TOOL = create("ego/tool");
	TagKey<Item> MELEE = create("weapon_type/melee");
	TagKey<Item> REMOTE = create("weapon_type/remote");
	TagKey<Item> GUN = create("weapon_type/gun");
	TagKey<Item> SPECIAL = create("weapon_type/special");

	private static TagKey<Item> create(String path) {
		return TagKey.create(Registries.ITEM, Lobecorp.id(path));
	}
}
