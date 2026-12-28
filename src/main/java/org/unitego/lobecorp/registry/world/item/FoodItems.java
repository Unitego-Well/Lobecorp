package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.containment.WarpItems;

public interface FoodItems {
	DeferredItem<? extends Item> CANNED_ENKEPHALIN = WarpItems.fuelItem();
}
