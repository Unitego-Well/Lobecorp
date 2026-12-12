package org.unitego.lobecorp.registry.translation;

import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.registry.world.item.EgoWeaponType;

import java.util.function.IntFunction;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface CreativeTabTranslationKeys {
	Component ALL = text("creative.lobecorp.all", "All", "全部");
	Component KNIFE = text("creative.lobecorp.weapon.knife", "Knife", "短刀");
	Component HAMMER = text("creative.lobecorp.weapon.hammer", "Hammer", "锤");
	Component FIST = text("creative.lobecorp.weapon.fist", "Fist", "拳套");
	Component SPEAR = text("creative.lobecorp.weapon.spear", "Spear", "长矛");
	Component MACE = text("creative.lobecorp.weapon.mace", "Mace", "钝器");
	Component AXE = text("creative.lobecorp.weapon.axe", "Axe", "斧");
	Component SWORDS = text("creative.lobecorp.weapon.swords", "Sword", "剑");
	Component CANNON = text("creative.lobecorp.weapon.cannon", "Cannon", "炮");
	Component PISTOL = text("creative.lobecorp.weapon.pistol", "Pistol", "手枪");
	Component RIFLE = text("creative.lobecorp.weapon.rifle", "Rifle", "步枪");
	Component CROSSBOW = text("creative.lobecorp.weapon.crossbow", "Crossbow", "弩");
	Component CUSTOM_MELEE = text("creative.lobecorp.weapon.custom_melee", "Special Melee", "特殊近战");
	Component CUSTOM_RANGED = text("creative.lobecorp.weapon.custom_ranged", "Special Ranged", "特殊远程");
	Component BACK = text("creative.lobecorp.curio.back", "Back", "背部");
	Component DEV_WEAPONS = text("creative.lobecorp.dev.weapons", "Test Weapons", "测试武器");
	Component DEV_ITEMS = text("creative.lobecorp.dev.items", "Test Items", "测试物品");
	Component DEV_BLOCKS = text("creative.lobecorp.dev.blocks", "Test Blocks", "测试方块");
	IntFunction<Component> EXPAND = hint("creative.lobecorp.expand", "Click to expand · %s items", "点击展开 · %s 件物品");
	IntFunction<Component> COLLAPSE = hint("creative.lobecorp.collapse", "Click to collapse · %s items", "点击收起 · %s 件物品");

	static Component weaponType(EgoWeaponType type) {
		return switch (type) {
			case KNIFE -> KNIFE;
			case HAMMER -> HAMMER;
			case FIST -> FIST;
			case SPEAR -> SPEAR;
			case MACE -> MACE;
			case AXE -> AXE;
			case SWORDS -> SWORDS;
			case CANNON -> CANNON;
			case PISTOL -> PISTOL;
			case RIFLE -> RIFLE;
			case CROSSBOW -> CROSSBOW;
			case CUSTOM_MELEE -> CUSTOM_MELEE;
			case CUSTOM_RANGED -> CUSTOM_RANGED;
		};
	}

	static Component groupHint(boolean expanded, int count) {
		return (expanded ? COLLAPSE : EXPAND).apply(count);
	}

	private static Component text(String key, String english, String chinese) {
		return Component.translatableWithFallback(register(key, english, chinese), english);
	}

	private static IntFunction<Component> hint(String key, String english, String chinese) {
		var translation = register(key, english, chinese);
		return count -> Component.translatableWithFallback(translation, english, count);
	}
}
