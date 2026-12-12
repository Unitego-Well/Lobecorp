package org.unitego.lobecorp.registry.translation;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

public class LangSetTest {
	private static <T> void checkDeferredEntry(Map<Supplier<? extends T>, String> entries,
	                                           BiConsumer<Supplier<T>, String> register) {
		Supplier<T> source = () -> {
			throw new AssertionError("登记翻译时提前解析了注册值");
		};
		register.accept(source, "First");
		register.accept(source, "First");
		assertThrows(IllegalStateException.class, () -> register.accept(source, "Conflicting"));
		assertEquals(Map.of(source, "First"), entries);
	}

	private static DeferredHolder<Item, Item> unboundItem(ResourceKey<Item> key) {
		return new DeferredHolder<>(key) {
			@Override
			protected @Nullable Registry<Item> getRegistry() {
				return null;
			}
		};
	}

	@TestFactory
	public List<DynamicTest> supplierEntriesRejectConflictsWithoutResolvingTheValue() {
		var labels = new LangHandler.LangSet();
		return List.of(
				dynamicTest("物品", () -> checkDeferredEntry(labels.items(), labels::itemText)),
				dynamicTest("方块", () -> checkDeferredEntry(labels.blocks(), labels::blockText)),
				dynamicTest("实体类型", () -> checkDeferredEntry(labels.entityTypes(), labels::entityTypeText)),
				dynamicTest("状态效果", () -> checkDeferredEntry(labels.mobEffects(), labels::mobEffectText)),
				dynamicTest("属性", () -> checkDeferredEntry(labels.attributes(), labels::attributeText)),
				dynamicTest("声音", () -> checkDeferredEntry(labels.soundEvents(), labels::soundEventText)));
	}

	@Test
	public void distinctUnboundHoldersForOneRegistryKeyShareOneTranslation() {
		var key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("test", "sample"));
		var first = unboundItem(key);
		var second = unboundItem(key);
		var labels = new LangHandler.LangSet();
		labels.itemText(first, "Sample");
		labels.itemText(second, "Sample");

		var conflict = assertThrows(IllegalStateException.class, () -> labels.itemText(second, "Changed"));
		assertTrue(conflict.getMessage().contains("test:sample"));
		assertEquals(Map.of(first, "Sample"), labels.items());
	}

	@Test
	public void tagOwnershipIncludesTheRegistryAndIsScopedToTheLanguage() {
		var id = Identifier.fromNamespaceAndPath("test", "sample");
		var itemTag = TagKey.create(Registries.ITEM, id);
		var blockTag = TagKey.create(Registries.BLOCK, id);
		var english = new LangHandler.LangSet();
		var chinese = new LangHandler.LangSet();
		english.tagKey(itemTag, "Items");
		english.tagKey(TagKey.create(Registries.ITEM, id), "Items");
		english.tagKey(blockTag, "Blocks");
		chinese.tagKey(itemTag, "物品");

		assertThrows(IllegalStateException.class, () -> english.tagKey(itemTag, "Blocks"));
		assertEquals(Map.of(itemTag, "Items", blockTag, "Blocks"), english.tagKeys());
		assertEquals(Map.of(itemTag, "物品"), chinese.tagKeys());
	}
}
