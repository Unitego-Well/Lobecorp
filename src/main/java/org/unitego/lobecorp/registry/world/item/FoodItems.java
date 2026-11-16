package org.unitego.lobecorp.registry.world.item;

import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.item.food.CannedEnkephalinItem;

public interface FoodItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredItem<CannedEnkephalinItem> CANNED_ENKEPHALIN = register("canned_enkephalin", "Canned Enkephalin", "罐装脑啡肽");

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredItem<CannedEnkephalinItem> register(String name, String enUs, String zhCn) {
		return LcItems.register(REGISTER, name, enUs, zhCn, CannedEnkephalinItem::new);
	}
}
