package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

/// 装备和武器分类标签的原版翻译键。
public interface EquipmentTagTranslationKeys {
	String EGO = register("tag.item.lobecorp.ego", "E.G.O", "E.G.O");
	String EGO_ARMOUR = register("tag.item.lobecorp.ego.armour", "E.G.O Armor", "E.G.O 护甲");
	String EGO_TOOL = register("tag.item.lobecorp.ego.tool", "E.G.O Tools", "E.G.O 工具");
	String EGO_WEAPON = register("tag.item.lobecorp.ego.weapon", "E.G.O Weapons", "E.G.O 武器");
	String WEAPON_TYPE_MELEE = register("tag.item.lobecorp.weapon_type.melee", "Melee Weapons", "近战武器");
	String WEAPON_TYPE_REMOTE = register("tag.item.lobecorp.weapon_type.remote", "Ranged Weapons", "远程武器");
	String WEAPON_TYPE_GUN = register("tag.item.lobecorp.weapon_type.gun", "Firearms", "枪械");
	String WEAPON_TYPE_SPECIAL = register("tag.item.lobecorp.weapon_type.special", "Special Weapons", "特殊武器");
	String WEAPON_TYPE_KNIFE = register("tag.item.lobecorp.weapon_type.knife", "Knives", "刀");
	String WEAPON_TYPE_HAMMER = register("tag.item.lobecorp.weapon_type.hammer", "Hammers", "锤");
	String WEAPON_TYPE_FIST = register("tag.item.lobecorp.weapon_type.fist", "Fist Weapons", "拳套");
	String WEAPON_TYPE_SPEAR = register("tag.item.lobecorp.weapon_type.spear", "Spears", "矛");
	String WEAPON_TYPE_MACE = register("tag.item.lobecorp.weapon_type.mace", "Maces", "钉锤");
	String WEAPON_TYPE_AXE = register("tag.item.lobecorp.weapon_type.axe", "Axes", "斧");
	String WEAPON_TYPE_SWORDS = register("tag.item.lobecorp.weapon_type.swords", "Swords", "剑");
	String WEAPON_TYPE_CANNON = register("tag.item.lobecorp.weapon_type.cannon", "Cannons", "炮");
	String WEAPON_TYPE_PISTOL = register("tag.item.lobecorp.weapon_type.pistol", "Pistols", "手枪");
	String WEAPON_TYPE_RIFLE = register("tag.item.lobecorp.weapon_type.rifle", "Rifles", "步枪");
	String WEAPON_TYPE_CROSSBOW = register("tag.item.lobecorp.weapon_type.crossbow", "Crossbows", "弩");
	String WEAPON_TYPE_CUSTOM_MELEE = register("tag.item.lobecorp.weapon_type.custom_melee", "Custom Melee Weapons", "自定义近战武器");
	String WEAPON_TYPE_CUSTOM_RANGED = register("tag.item.lobecorp.weapon_type.custom_ranged", "Custom Ranged Weapons", "自定义远程武器");
}
