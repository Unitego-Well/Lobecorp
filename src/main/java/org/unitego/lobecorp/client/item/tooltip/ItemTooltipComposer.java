package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;

/// 正常模式保留原 tooltip；详细模式按固定顺序清空重建。
public final class ItemTooltipComposer {
	private ItemTooltipComposer() {
	}

	public static void normal(List<Component> tooltip, @Nullable Component dangerLevel,
	                          Component expandHint,
	                          List<Component> status, List<Component> advanced) {
		if (dangerLevel != null) {
			tooltip.add(1, dangerLevel);
		}
		if (!expandHint.equals(Component.empty())) {
			tooltip.add(dangerLevel == null ? 1 : 2, expandHint.copy().withStyle(ChatFormatting.GRAY));
		}
		var insertion = advanced.isEmpty() ? tooltip.size() : tooltip.lastIndexOf(advanced.getFirst());
		tooltip.addAll(insertion, status);
	}

	public static void detailed(List<Component> tooltip, Component name, @Nullable Component dangerLevel,
	                            List<Component> skills, List<Component> requirements) {
		tooltip.clear();
		tooltip.add(name);
		if (dangerLevel != null) {
			tooltip.add(dangerLevel);
		}
		tooltip.addAll(skills);
		tooltip.addAll(requirements);
	}
}
