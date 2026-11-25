package org.unitego.lobecorp.registry.world.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import org.unitego.lobecorp.registry.world.LcLevels;
import org.unitego.lobecorp.world.item.component.WarpAnchor;
import org.unitego.lobecorp.world.item.tool.WarpAnchorItem;

import java.util.List;

public interface WarpItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredItem<WarpAnchorItem> WARP_ANCHOR = registerWarpAnchor(
			"warp_anchor", "WARP Jump Anchor", "WARP迁跃锚", WarpAnchor.EMPTY);
	DeferredItem<WarpAnchorItem> WARP_ANCHOR_BACKSTREETS_MIDNIGHT = registerWarpAnchor(
			"warp_anchor_backstreets_midnight", "WARP Jump Anchor - Backstreets at Midnight", "WARP迁跃锚-后巷深宵",
			WarpAnchor.EMPTY.withAnchor(WarpAnchor.Destination.surface(LcLevels.MIDNIGHT_CLEANUP)).withAnchorEditable(false));

	static DeferredItem<WarpAnchorItem> registerWarpAnchor(String name, String enUs, String zhCn, WarpAnchor data) {
		return registerWarpAnchor(name, enUs, zhCn, data, TranslationRegistry.register("item.lobecorp.warp_anchor.description",
				"The destination is set. The wishes of accompanying personnel are outside our remit.",
				"目的地已经确定。同行者的意愿不在受理范围内。"));
	}

	private static DeferredItem<WarpAnchorItem> registerWarpAnchor(String name, String enUs, String zhCn, WarpAnchor data,
	                                                             String descriptionKey) {
		return LcItems.register(REGISTER, name, enUs, zhCn, WarpAnchorItem::new,
				properties -> properties.stacksTo(1).component(LcDataComponents.WARP_ANCHOR.get(), data)
						.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(descriptionKey)))));
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
