package org.unitego.lobecorp.world.item.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.util.function.Consumer;

public class DormantEggItem extends Item {
	public DormantEggItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	public static void give(Player player, DormantEggData egg) {
		player.getInventory().placeItemBackInInventory(create(egg));
	}

	public static ItemStack create(DormantEggData egg) {
		var stack = new ItemStack(LcItems.DORMANT_EGG.get());
		stack.set(LcDataComponents.DORMANT_EGG.get(), egg);
		return stack;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	                            Consumer<Component> tooltip, TooltipFlag flag) {
		var egg = stack.get(LcDataComponents.DORMANT_EGG.get());
		if (egg == null) {
			return;
		}

		tooltip.accept(Component.translatable(ContainmentTranslationKeys.EGG_DEFINITION, egg.definition().identifier().toString()));
		if (egg.relocated()) {
			tooltip.accept(Component.translatable(ContainmentTranslationKeys.EGG_RELOCATED));
		}
		if (egg.originCorePos().isPresent()) {
			tooltip.accept(Component.translatable(ContainmentTranslationKeys.EGG_RETURN));
		}
	}
}
