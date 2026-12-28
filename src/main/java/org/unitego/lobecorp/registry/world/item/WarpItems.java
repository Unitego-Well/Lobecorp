package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.LcLevels;

public interface WarpItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredItem<? extends Item> WARP_ANCHOR = org.unitego.containment.WarpItems.anchorItem();
	DeferredItem<Item> WARP_ANCHOR_BACKSTREETS_MIDNIGHT = LcItems.register(REGISTER,
			"warp_anchor_backstreets_midnight", "WARP Jump Anchor - Backstreets at Midnight", "WARP迁跃锚-后巷深宵",
			properties -> org.unitego.containment.WarpItems.fixedAnchor(properties, LcLevels.MIDNIGHT_CLEANUP));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
