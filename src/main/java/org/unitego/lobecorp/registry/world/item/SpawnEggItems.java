package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.translation.LangHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;
import org.unitego.lobecorp.world.item.spawn.LcSpawnEggItem;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public interface SpawnEggItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);

	DeferredItem<SpawnEggItem> THE_QUEEN_OF_HATRED = specimenEgg("The Queen Of Hatred", "憎恶皇后",
			AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED);

	DeferredItem<LcSpawnEggItem> SWEEPER = register("sweeper", "Sweeper", "清道夫", OrdealEntityTypes.SWEEPER);
	DeferredItem<SpawnEggItem> TRAINING_RABBITS = specimenEgg("Training Rabbits", "训练兔兔",
			AbnormalitieEntityTypes.TRAINING_RABBITS);
	DeferredItem<LcSpawnEggItem> FRUIT_OF_UNDERSTANDING = register("fruit_of_understanding", "Fruit of Understanding", "理解的果实",
			OrdealEntityTypes.FRUIT_OF_UNDERSTANDING);
	DeferredItem<LcSpawnEggItem> GRANT_US_LOVE = register("grant_us_love", "Grant Us Love", "请给我们爱！！！",
			OrdealEntityTypes.GRANT_US_LOVE);

	Map<String, DeferredItem<SpawnEggItem>> CATALOG_ABNORMALITIES = registerCatalogAbnormalities();

	private static Map<String, DeferredItem<SpawnEggItem>> registerCatalogAbnormalities() {
		var items = new LinkedHashMap<String, DeferredItem<SpawnEggItem>>();
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var holder = AbnormalitieEntityTypes.CATALOG_STAND_INS.get(entry.id());
			if (holder != null) {
				items.put(entry.id(), specimenEgg(entry.english(), entry.chinese(), holder));
			}
		}
		return Collections.unmodifiableMap(items);
	}

	private static DeferredItem<SpawnEggItem> specimenEgg(String english, String chinese,
	                                                     DeferredHolder<EntityType<?>, ? extends EntityType<?>> type) {
		var egg = CatalogTypes.egg(type.getId().getPath());
		LangHandler.creates(Lobecorp.NAMESPACE, english + " Spawn Egg", chinese + "刷怪蛋",
				(lang, text) -> lang.itemText(egg, text));
		return egg;
	}

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
	}

	static DeferredItem<LcSpawnEggItem> register(String name, String enUs, String zhCn,
	                                             Supplier<? extends EntityType<?>> entityType) {
		return register(name, enUs, zhCn, UnaryOperator.identity(), entityType);
	}

	static DeferredItem<LcSpawnEggItem> register(String name, String enUs, String zhCn,
	                                             UnaryOperator<Item.Properties> properties, Supplier<? extends EntityType<?>> entityType) {
		return LcItems.register(REGISTER, name + "_spawn_egg", enUs + " Spawn Egg",
				zhCn + "刷怪蛋", p -> new LcSpawnEggItem(entityType, p), properties);
	}
}
