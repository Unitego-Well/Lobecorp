package org.unitego.lobecorp.registry.world.item;

import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.world.item.food.CannedEnkephalinItem;

public interface FoodItems {
	DeferredItem<CannedEnkephalinItem> CANNED_ENKEPHALIN = LcItems.register(LcItems.REGISTER, "canned_enkephalin", "Canned Enkephalin", "罐装脑啡肽", CannedEnkephalinItem::new);

	static void init() {
	}
}
