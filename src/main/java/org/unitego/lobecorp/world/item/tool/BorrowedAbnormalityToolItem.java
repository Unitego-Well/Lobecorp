package org.unitego.lobecorp.world.item.tool;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.item.component.BorrowedToolData;

public final class BorrowedAbnormalityToolItem extends Item {
	public BorrowedAbnormalityToolItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	public static ItemStack create(BorrowedToolData data) {
		var stack = new ItemStack(LcItems.BORROWED_ABNORMALITY_TOOL.get());
		stack.set(LcDataComponents.BORROWED_ABNORMALITY_TOOL.get(), data);
		return stack;
	}
}
