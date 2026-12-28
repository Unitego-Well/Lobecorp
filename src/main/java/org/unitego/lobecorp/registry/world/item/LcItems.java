package org.unitego.lobecorp.registry.world.item;

import org.unitego.lobecorp.registry.translation.StationTranslationKeys;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.registry.translation.LangHandler;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface LcItems {
	static void init(IEventBus iEventBus) {
		StationTranslationKeys.register();
		SpawnEggItems.init();
		TestItems.init(iEventBus);
		WarpItems.init(iEventBus);
		EgoCuriosItems.init();
		EgoWeaponItems.init(iEventBus);
		EgoArmorItems.init();
	}

	static <I extends Item> DeferredItem<I> register(
			DeferredRegister.Items register,
			String name, String enUs, String zhCn,
			Function<Item.Properties, ? extends I> func, UnaryOperator<Item.Properties> properties
	) {
		DeferredItem<I> holder = register.registerItem(name, func, properties);
		LangHandler.creates(register.getNamespace(), enUs, zhCn,
				(langSet, txt) -> langSet.itemText(holder, txt));
		return holder;
	}

	static <I extends Item> DeferredItem<I> register(
			DeferredRegister.Items register,
			String name, String enUs, String zhCn,
			Function<Item.Properties, ? extends I> func
	) {
		return register(register, name, enUs, zhCn, func, UnaryOperator.identity());
	}
}
