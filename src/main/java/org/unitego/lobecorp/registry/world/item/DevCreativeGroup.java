package org.unitego.lobecorp.registry.world.item;

import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.registry.translation.CreativeTabTranslationKeys;

/// 开发创造栏的按类型分组定义，新增测试武器/物品/方块时按类型自动归组。
public enum DevCreativeGroup {
	TEST_WEAPONS("W", CreativeTabTranslationKeys.DEV_WEAPONS),
	TEST_ITEMS("I", CreativeTabTranslationKeys.DEV_ITEMS),
	TEST_BLOCKS("B", CreativeTabTranslationKeys.DEV_BLOCKS);

	private final String shortLabel;
	private final Component title;

	DevCreativeGroup(String shortLabel, Component title) {
		this.shortLabel = shortLabel;
		this.title = title;
	}

	public Component shortLabel() {
		return Component.literal(shortLabel);
	}

	public Component title() {
		return title;
	}

	public boolean matches(ItemStack stack) {
		return classify(stack) == this;
	}

	public static DevCreativeGroup classify(ItemStack stack) {
		var item = stack.getItem();
		if (IEgoWeapon.provider(item) instanceof IEgoWeapon) {
			return TEST_WEAPONS;
		}
		if (item instanceof BlockItem) {
			return TEST_BLOCKS;
		}
		return TEST_ITEMS;
	}
}
