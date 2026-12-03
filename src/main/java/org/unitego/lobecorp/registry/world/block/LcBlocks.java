package org.unitego.lobecorp.registry.world.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentAlarmLampBlock;
import org.unitego.lobecorp.world.containment.room.FacilityStationBlock;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.ContainmentGateBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentGatePartBlock;
import org.unitego.lobecorp.world.containment.room.CustomDoorNodeBlock;
import org.unitego.lobecorp.world.containment.room.ObservationWindowBlock;
import org.unitego.lobecorp.world.containment.room.QliphothSuppressorBlock;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface LcBlocks {
	DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(Lobecorp.NAMESPACE);
	DeferredBlock<FacilityStationBlock> WORK_TERMINAL = registerStation(
			"work_terminal", "Containment Work Terminal", "收容工作终端", FacilityStations.Kind.TERMINAL);
	DeferredBlock<FacilityStationBlock> FACILITY_CONSOLE = registerStation(
			"facility_console", "Facility Control Console", "设施总控台", FacilityStations.Kind.CONTROL_CONSOLE);
	DeferredBlock<FacilityStationBlock> EGO_RESEARCH_BENCH = registerStation(
			"ego_research_bench", "E.G.O Research Bench", "E.G.O 研发台", FacilityStations.Kind.RESEARCH_BENCH);
	DeferredBlock<ContainmentCoreBlock> CONTAINMENT_CORE = register(REGISTER,
			"containment_core", "Containment Core", "收容核心", ContainmentCoreBlock::new,
			properties -> properties.strength(4, 12).requiresCorrectToolForDrops());
	DeferredBlock<AirtightDoorBlock> AIRTIGHT_DOOR = register(REGISTER,
			"airtight_door", "Airtight Door", "气密隔离门", AirtightDoorBlock::new,
			properties -> properties.strength(4, 12).noOcclusion()
					.lightLevel(state -> state.getValue(AirtightDoorBlock.HALF) == DoubleBlockHalf.UPPER
							? state.getValue(AirtightDoorBlock.LAMP).lightLevel() : 0));
	DeferredBlock<ContainmentGateBlock> HEAVY_BLAST_DOOR = registerGate("heavy_blast_door", "Heavy Hydraulic Blast Door",
			"重型液压防爆门", DangerLevel.WAW, 8, 16);
	DeferredBlock<ContainmentGateBlock> QLIPHOTH_ENERGY_GATE = registerGate("qliphoth_energy_gate", "Qliphoth Energy Gate",
			"逆卡巴拉能量闸门", DangerLevel.ALEPH, 12, 24);
	DeferredBlock<ContainmentGatePartBlock> CONTAINMENT_GATE_PART = register(REGISTER, "containment_gate_part",
			"Containment Gate Part", "收容门组件", ContainmentGatePartBlock::new,
			properties -> properties.strength(8, 16).noOcclusion().dynamicShape().noLootTable());
	DeferredBlock<CustomDoorNodeBlock> CUSTOM_DOOR_NODE = register(REGISTER, "custom_door_node", "Custom Door Node",
			"自定义门控节点", CustomDoorNodeBlock::new, properties -> properties.strength(5, 12).noOcclusion());
	DeferredBlock<QliphothSuppressorBlock> QLIPHOTH_SUPPRESSOR = register(REGISTER, "qliphoth_suppressor", "Qliphoth Suppressor",
			"逆卡巴拉抑止器", QliphothSuppressorBlock::new, properties -> properties.strength(5, 12));
	DeferredBlock<ObservationWindowBlock> BLAST_OBSERVATION_WINDOW = register(REGISTER, "blast_observation_window",
			"One-Way Blast Observation Window", "单向防爆观测窗", ObservationWindowBlock::new,
			properties -> properties.strength(5, 12).noOcclusion());
	DeferredBlock<ContainmentAlarmLampBlock> CONTAINMENT_ALARM_LAMP = register(REGISTER, "containment_alarm_lamp",
			"Containment Alarm Lamp", "收容警报灯", ContainmentAlarmLampBlock::new,
			properties -> properties.strength(3, 8).lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 15 : 0));
	DeferredBlock<FacilityStationBlock> SPECIAL_ARCHIVE_TERMINAL = registerStation("special_archive_terminal",
			"Special Archive Terminal", "特殊档案终端", FacilityStations.Kind.SPECIAL_ARCHIVE);

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
	}

	private static DeferredBlock<ContainmentGateBlock> registerGate(String name, String english, String chinese,
	                                                             DangerLevel rating, float hardness, float resistance) {
		return register(REGISTER, name, english, chinese, properties -> new ContainmentGateBlock(properties, rating),
				properties -> properties.strength(hardness, resistance).noOcclusion());
	}

	private static DeferredBlock<FacilityStationBlock> registerStation(String name, String english, String chinese,
	                                                                  FacilityStations.Kind kind) {
		return register(REGISTER, name, english, chinese, properties -> new FacilityStationBlock(properties, kind),
				properties -> properties.strength(3, 8));
	}

	static <B extends Block> DeferredBlock<B> register(
			DeferredRegister.Blocks register,
			String name, String enUs, String zhCn,
			Function<BlockBehaviour.Properties, ? extends B> func,
			UnaryOperator<BlockBehaviour.Properties> properties
	) {
		DeferredBlock<B> holder = register.registerBlock(name, func, properties);
		LangHandler.creates(register.getNamespace(), enUs, zhCn,
				(langSet, txt) -> langSet.blockText(holder, txt));
		return holder;
	}

	static <B extends Block> DeferredBlock<B> register(
			DeferredRegister.Blocks register,
			String name, String enUs, String zhCn,
			Function<BlockBehaviour.Properties, ? extends B> func
	) {
		return register(register, name, enUs, zhCn, func, UnaryOperator.identity());
	}
}
