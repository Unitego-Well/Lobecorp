package org.unitego.lobecorp.registry.world.item;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.translation.LangHandler;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public interface SpawnEggItems {

	DeferredItem<SpawnEggItem> THE_QUEEN_OF_HATRED = specimenEgg("The Queen Of Hatred", "憎恶皇后",
			AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED);

	DeferredItem<SpawnEggItem> SWEEPER = register("sweeper", "Sweeper", "清道夫");
	DeferredItem<SpawnEggItem> TRAINING_RABBITS = specimenEgg("Training Rabbits", "训练兔兔",
			AbnormalitieEntityTypes.TRAINING_RABBITS);
	DeferredItem<SpawnEggItem> FRUIT_OF_UNDERSTANDING = register("fruit_of_understanding", "Fruit of Understanding", "理解的果实");
	DeferredItem<SpawnEggItem> GRANT_US_LOVE = register("grant_us_love", "Grant Us Love", "请给我们爱！！！");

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

	static void init() {
		if (CATALOG_ABNORMALITIES.size() != AbnormalitieEntityTypes.CATALOG_STAND_INS.size()) {
			throw new IllegalStateException("Missing catalog spawn eggs");
		}
	}

	static DeferredItem<SpawnEggItem> register(String name, String english, String chinese) {
		var id = Identifier.fromNamespaceAndPath("containment", name + "_spawn_egg");
		TranslationRegistry.register(id.toLanguageKey("item"), english + " Spawn Egg", chinese + "刷怪蛋");
		return DeferredItem.createItem(id);
	}
}
