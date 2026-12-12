package org.unitego.lobecorp.registry.world.item;

import org.unitego.lobecorp.world.item.tool.BorrowedAbnormalityToolItem;
import org.unitego.lobecorp.world.item.block.ContainmentGateBlockItem;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.item.tool.AwakeningCatalystItem;
import org.unitego.lobecorp.world.item.tool.ContainmentEncapsulatorItem;
import org.unitego.lobecorp.world.item.tool.DormantEggItem;
import org.unitego.lobecorp.world.item.tool.FacilityLinkerItem;
import org.unitego.lobecorp.world.item.tool.RelocationSealerItem;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface LcItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredItem<BlockItem> CONTAINMENT_CORE = REGISTER.registerSimpleBlockItem(LcBlocks.CONTAINMENT_CORE);
	DeferredItem<BlockItem> AIRTIGHT_DOOR = REGISTER.registerSimpleBlockItem(LcBlocks.AIRTIGHT_DOOR);
	DeferredItem<BlockItem> WORK_TERMINAL = REGISTER.registerSimpleBlockItem(LcBlocks.WORK_TERMINAL);
	DeferredItem<BlockItem> FACILITY_CONSOLE = REGISTER.registerSimpleBlockItem(LcBlocks.FACILITY_CONSOLE);
	DeferredItem<BlockItem> EGO_RESEARCH_BENCH = REGISTER.registerSimpleBlockItem(LcBlocks.EGO_RESEARCH_BENCH);
	DeferredItem<ContainmentGateBlockItem> HEAVY_BLAST_DOOR = REGISTER.registerItem("heavy_blast_door",
			properties -> new ContainmentGateBlockItem(LcBlocks.HEAVY_BLAST_DOOR.get(), properties.useBlockDescriptionPrefix()));
	DeferredItem<ContainmentGateBlockItem> QLIPHOTH_ENERGY_GATE = REGISTER.registerItem("qliphoth_energy_gate",
			properties -> new ContainmentGateBlockItem(LcBlocks.QLIPHOTH_ENERGY_GATE.get(), properties.useBlockDescriptionPrefix()));
	DeferredItem<BlockItem> CUSTOM_DOOR_NODE = REGISTER.registerSimpleBlockItem(LcBlocks.CUSTOM_DOOR_NODE);
	DeferredItem<BlockItem> QLIPHOTH_SUPPRESSOR = REGISTER.registerSimpleBlockItem(LcBlocks.QLIPHOTH_SUPPRESSOR);
	DeferredItem<BlockItem> BLAST_OBSERVATION_WINDOW = REGISTER.registerSimpleBlockItem(LcBlocks.BLAST_OBSERVATION_WINDOW);
	DeferredItem<BlockItem> CONTAINMENT_ALARM_LAMP = REGISTER.registerSimpleBlockItem(LcBlocks.CONTAINMENT_ALARM_LAMP);
	DeferredItem<BlockItem> SPECIAL_ARCHIVE_TERMINAL = REGISTER.registerSimpleBlockItem(LcBlocks.SPECIAL_ARCHIVE_TERMINAL);
	DeferredItem<Item> REPRESSION_SUPPRESSOR = register(REGISTER, "repression_suppressor",
			"Repression Suppressor", "压迫抑止具", Item::new, properties -> properties.stacksTo(1));
	DeferredItem<Item> ANOMALY_TRACE_CARRIER = register(REGISTER, "anomaly_trace_carrier",
			"Anomaly Trace Carrier", "异常痕迹载体", Item::new);
	DeferredItem<Item> ECHO_SHARD = register(REGISTER, "echo_shard", "Echo Fragment", "回响碎片", Item::new);
	DeferredItem<DormantEggItem> DORMANT_EGG = register(REGISTER, "dormant_egg",
			"Dormant Egg", "休眠卵", DormantEggItem::new);
	DeferredItem<BorrowedAbnormalityToolItem> BORROWED_ABNORMALITY_TOOL = register(REGISTER, "borrowed_abnormality_tool",
			"Borrowed Abnormality Tool", "借用异想体工具", BorrowedAbnormalityToolItem::new);
	DeferredItem<ContainmentEncapsulatorItem> CONTAINMENT_ENCAPSULATOR = register(REGISTER, "containment_encapsulator",
			"Containment Encapsulator", "收容封装具", ContainmentEncapsulatorItem::new);
	DeferredItem<RelocationSealerItem> RELOCATION_SEALER = register(REGISTER, "relocation_sealer",
			"Relocation Sealer", "封存迁移具", RelocationSealerItem::new);
	DeferredItem<FacilityLinkerItem> FACILITY_LINKER = register(REGISTER, "facility_linker",
			"Facility Linker", "设施连接器", FacilityLinkerItem::new);
	DeferredItem<AwakeningCatalystItem> ZAYIN_CATALYST = registerCatalyst(DangerLevel.ZAYIN, "ZAYIN Awakening Catalyst", "ZAYIN 唤醒触媒");
	DeferredItem<AwakeningCatalystItem> TETH_CATALYST = registerCatalyst(DangerLevel.TETH, "TETH Awakening Catalyst", "TETH 唤醒触媒");
	DeferredItem<AwakeningCatalystItem> HE_CATALYST = registerCatalyst(DangerLevel.HE, "HE Awakening Catalyst", "HE 唤醒触媒");
	DeferredItem<AwakeningCatalystItem> WAW_CATALYST = registerCatalyst(DangerLevel.WAW, "WAW Awakening Catalyst", "WAW 唤醒触媒");
	DeferredItem<AwakeningCatalystItem> ALEPH_CATALYST = registerCatalyst(DangerLevel.ALEPH, "ALEPH Awakening Catalyst", "ALEPH 唤醒触媒");

	private static DeferredItem<AwakeningCatalystItem> registerCatalyst(DangerLevel rating, String english, String chinese) {
		return register(REGISTER, "awakening_catalyst_" + rating.getSerializedName(), english, chinese,
				properties -> new AwakeningCatalystItem(properties, rating),
				properties -> properties.component(LcDataComponents.DANGER_LEVEL.get(), rating));
	}

	static void init(IEventBus iEventBus) {
		FoodItems.init(iEventBus);
		TestItems.init(iEventBus);
		WarpItems.init(iEventBus);
		REGISTER.register(iEventBus);
		EgoCuriosItems.init(iEventBus);
		EgoWeaponItems.init(iEventBus);
		EgoArmorItems.init(iEventBus);
		SpawnEggItems.init(iEventBus);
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
