package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;

/// 正常模式保留原 tooltip；详细模式按固定顺序清空重建。
public final class ItemTooltipComposer {
	private ItemTooltipComposer() {
	}

	public static void normal(List<Component> tooltip, @Nullable Component dangerLevel,
	                          List<Component> pending, Component expandHint,
	                          List<Component> requirements, List<Component> advanced) {
		if (dangerLevel != null) {
			tooltip.add(1, dangerLevel);
		}
		var insertion = advanced.isEmpty() ? tooltip.size() : tooltip.lastIndexOf(advanced.getFirst());
		tooltip.addAll(insertion, pending);
		insertion += pending.size();
		if (!expandHint.equals(Component.empty())) {
			tooltip.add(insertion++, expandHint);
		}
		tooltip.addAll(insertion, requirements);
	}

	public static void detailed(List<Component> tooltip, Component name, @Nullable Component dangerLevel,
	                            List<Component> description, List<Component> requirements,
	                            List<Component> advanced) {
		tooltip.clear();
		tooltip.add(name);
		if (dangerLevel != null) {
			tooltip.add(dangerLevel);
		}
		tooltip.addAll(description);
		tooltip.addAll(requirements);
		tooltip.addAll(advanced);
	}
}
