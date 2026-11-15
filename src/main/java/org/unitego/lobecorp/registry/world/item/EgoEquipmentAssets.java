package org.unitego.lobecorp.registry.world.item;

import java.util.Set;

/// 仅完整的来源护甲模型与纹理启用Geo穿戴渲染，其余保留原版外观占位。
public interface EgoEquipmentAssets {
	Set<String> GEO_ARMOR_SUITS = Set.of("in_the_name_of_love_and_hate", "magic_bullet");
	Set<String> ARMOR_ICONS = Set.of("in_the_name_of_love_and_hate_boots", "in_the_name_of_love_and_hate_chestplate", "in_the_name_of_love_and_hate_leggings", "magic_bullet_boots", "magic_bullet_chestplate", "magic_bullet_leggings");
}
