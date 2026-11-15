package org.unitego.lobecorp.events.client;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.tooltip.ItemAttributeTooltip;
import org.unitego.lobecorp.client.item.tooltip.ItemTooltipComposer;
import org.unitego.lobecorp.client.item.tooltip.ItemTooltipKeyMappings;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class EgoEquipmentTooltipEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onTooltip(ItemTooltipEvent event) {
		var stack = event.getItemStack();
		var tooltip = event.getToolTip();
		if (tooltip.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()
				.equals(Lobecorp.NAMESPACE)) {
			return;
		}
		var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
		if (!event.getFlags().isCreative() && display.hideTooltip()) {
			return;
		}

		ItemAttributeTooltip.normalize(tooltip);
		var advanced = advancedLines(stack, event.getFlags(), tooltip);
		var danger = DangerLevelUtil.get(stack)
				.map(level -> Component.literal(level.name()).withColor(level.rgb()))
				.orElse(null);
		var requirements = requirementsLines(stack, event.getEntity());
		if (ItemTooltipKeyMappings.detailed()) {
			ItemTooltipComposer.normal(tooltip, danger, List.of(), Component.empty(), requirements, advanced);
		} else {
			ItemTooltipComposer.normal(tooltip, danger, pendingLines(stack), ItemTooltipKeyMappings.hint(),
					requirements, advanced);
		}
	}

	/// 只保留 F3+H 的原版物品 ID 与组件数量，位置保持在重建后的末尾。
	private static List<Component> advancedLines(ItemStack stack, TooltipFlag flag, List<Component> tooltip) {
		if (!flag.isAdvanced()) {
			return List.of();
		}
		var id = Component.literal(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
				.withStyle(ChatFormatting.DARK_GRAY);
		var count = stack.getComponents().size();
		var countLine = count > 0
				? Component.translatable("item.components", count).withStyle(ChatFormatting.DARK_GRAY)
				: null;
		for (var index = tooltip.size() - 1; index > 0; index--) {
			if (!tooltip.get(index).equals(id)) {
				continue;
			}
			if (index + 1 < tooltip.size() && tooltip.get(index + 1).equals(countLine)) {
				return List.of(tooltip.get(index), tooltip.get(index + 1));
			}
			return List.of(tooltip.get(index));
		}
		return List.of();
	}

	private static List<Component> descriptionLines(ItemStack stack) {
		var lore = stack.get(DataComponents.LORE);
		return lore == null ? List.of() : List.copyOf(lore.styledLines());
	}

	private static List<Component> requirementsLines(ItemStack stack, Player player) {
		var requirements = stack.get(LcDataComponents.VIRTUE_REQUIREMENTS.get());
		if (requirements == null) {
			return List.of();
		}
		var lines = new ArrayList<Component>();
		if (player != null && !requirements.canUse(player)) {
			lines.add(Component.translatable(EgoEquipmentTranslationKeys.CANNOT_USE)
					.withStyle(ChatFormatting.RED));
		}
		requirements.addToTooltip(lines::add);
		return lines;
	}

	private static List<Component> pendingLines(ItemStack stack) {
		var pending = stack.get(LcDataComponents.EQUIPMENT_PENDING.get());
		if (pending == null) {
			return List.of();
		}
		var lines = new ArrayList<Component>();
		pending.addToTooltip(lines::add);
		return lines;
	}
}
