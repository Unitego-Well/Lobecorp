package org.unitego.lobecorp.registry.world.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.egocurios.GiftItems;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

import java.util.function.UnaryOperator;

public interface LcCreativeModeTabs {
	DeferredRegister<CreativeModeTab> REGISTER = Lobecorp.register(BuiltInRegistries.CREATIVE_MODE_TAB);

	DeferredHolder<CreativeModeTab, CreativeModeTab> DEFAULT = register(REGISTER, "lobecorp", "Lobecorp Tools", "脑叶公司·工具",
			b -> b.icon(() -> WarpItems.WARP_ANCHOR.get().getDefaultInstance()), (_, output) -> {
				output.accept(WarpItems.WARP_ANCHOR.get());
				output.accept(WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.get());
				output.accept(LcItems.WORK_TERMINAL.get());
				output.accept(LcItems.FACILITY_CONSOLE.get());
				output.accept(LcItems.EGO_RESEARCH_BENCH.get());
				output.accept(LcItems.CONTAINMENT_CORE.get());
				output.accept(LcItems.AIRTIGHT_DOOR.get());
				output.accept(LcItems.HEAVY_BLAST_DOOR.get());
				output.accept(LcItems.QLIPHOTH_ENERGY_GATE.get());
				output.accept(LcItems.CUSTOM_DOOR_NODE.get());
				output.accept(LcItems.QLIPHOTH_SUPPRESSOR.get());
				output.accept(LcItems.BLAST_OBSERVATION_WINDOW.get());
				output.accept(LcItems.CONTAINMENT_ALARM_LAMP.get());
				output.accept(LcItems.SPECIAL_ARCHIVE_TERMINAL.get());
				output.accept(LcItems.FACILITY_LINKER.get());
				output.accept(LcItems.DORMANT_EGG.get());
				output.accept(LcItems.CONTAINMENT_ENCAPSULATOR.get());
				output.accept(LcItems.RELOCATION_SEALER.get());
				output.accept(LcItems.ZAYIN_CATALYST.get());
				output.accept(LcItems.TETH_CATALYST.get());
				output.accept(LcItems.HE_CATALYST.get());
				output.accept(LcItems.WAW_CATALYST.get());
				output.accept(LcItems.ALEPH_CATALYST.get());
				output.accept(LcItems.REPRESSION_SUPPRESSOR.get());
				output.accept(LcItems.ANOMALY_TRACE_CARRIER.get());
				output.accept(LcItems.ECHO_SHARD.get());
			});
	DeferredHolder<CreativeModeTab, CreativeModeTab> FOOD = register(REGISTER, "food", "Lobecorp Food", "脑叶公司·食物",
			b -> b.icon(() -> FoodItems.CANNED_ENKEPHALIN.get().getDefaultInstance()),
			(_, output) -> output.accept(FoodItems.CANNED_ENKEPHALIN.get()));
	DeferredHolder<CreativeModeTab, CreativeModeTab> SPAWN_EGGS = register(REGISTER, "spawn_eggs", "Lobecorp Spawn Eggs", "脑叶公司·刷怪蛋",
			b -> b.icon(() -> SpawnEggItems.SWEEPER.get().getDefaultInstance()),
			(_, output) -> addRegistryItem(SpawnEggItems.REGISTER, output));
	DeferredHolder<CreativeModeTab, CreativeModeTab> EGO_CURIOS = register(REGISTER, "ego_curios", "E.G.O Gifts", "E.G.O饰品",
			b -> b.withSearchBar().icon(() -> EgoCuriosItems.BENEDICTION.get().getDefaultInstance()),
			(_, _) -> {});

	DeferredHolder<CreativeModeTab, CreativeModeTab> EGO_WEAPONS = register(REGISTER, "ego_weapons", "E.G.O Weapons", "E.G.O武器",
			b -> b.withSearchBar().icon(() -> EgoWeaponItems.PENITENCE.get().getDefaultInstance()),
			(_, output) -> EgoWeaponItems.BUILDERS.keySet().forEach(item -> output.accept(item.get())));
	DeferredHolder<CreativeModeTab, CreativeModeTab> EGO_ARMOR = register(REGISTER, "ego_armor", "E.G.O Armor", "E.G.O护甲",
			b -> b.withSearchBar().icon(() -> EgoArmorItems.PENITENCE_SUIT.item().get().getDefaultInstance()),
			(_, output) -> EgoArmorItems.entries().forEach(item -> output.accept(item.get())));
	DeferredHolder<CreativeModeTab, CreativeModeTab> DEV = register(REGISTER, "dev", "Lobecorp Dev", "脑叶公司·开发",
			b -> b.withSearchBar().icon(() -> TestItems.SUSPENDED_BELL.get().getDefaultInstance()),
			(_, output) -> addGroupedRegistryItems(TestItems.REGISTER, output));

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
		GiftItems.creativeTab(EGO_CURIOS::getKey);
		EgoCreativeTabLayouts.register();
	}

	static DeferredHolder<CreativeModeTab, CreativeModeTab> register(
			DeferredRegister<CreativeModeTab> registry,
			String name, String enUs, String zhCn,
			UnaryOperator<CreativeModeTab.Builder> builder,
			CreativeModeTab.DisplayItemsGenerator displayItemsGenerator
	) {
		DeferredHolder<CreativeModeTab, CreativeModeTab> register = registry.register(name, () -> builder.apply(CreativeModeTab.builder()
				.title(Component.translatable("itemGroup." + registry.getNamespace() + "." + name))
				.displayItems(displayItemsGenerator)).build());
		String namespace = registry.getNamespace();
		String key = "itemGroup." + namespace + "." + name;
		LangHandler.creates(namespace, enUs, zhCn,
				(langSet, txt) -> langSet.add(key, txt));
		return register;
	}

	static void addRegistryItem(DeferredRegister.Items registry, CreativeModeTab.Output output) {
		registry.getEntries().forEach(entry -> output.accept(entry.get()));
	}

	static void addGroupedRegistryItems(DeferredRegister.Items registry, CreativeModeTab.Output output) {
		var stacks = registry.getEntries().stream().map(entry -> entry.get().getDefaultInstance()).toList();
		for (var group : DevCreativeGroup.values()) {
			stacks.stream().filter(group::matches).forEach(output::accept);
		}
	}
}
