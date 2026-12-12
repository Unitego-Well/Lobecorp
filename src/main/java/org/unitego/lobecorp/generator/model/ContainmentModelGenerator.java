package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.BlockModelDefinitionGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentGatePartBlock;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class ContainmentModelGenerator {
	public static void generate(BlockModelGenerators blocks, ItemModelOutput items) {
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(LcBlocks.CONTAINMENT_CORE.get(),
				BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/iron_block"))));
		items.accept(LcItems.CONTAINMENT_CORE.get(),
				ItemModelUtils.plainModel(Identifier.withDefaultNamespace("block/iron_block")));
		station(blocks, items, LcBlocks.WORK_TERMINAL.get(), "observer");
		station(blocks, items, LcBlocks.FACILITY_CONSOLE.get(), "iron_block");
		station(blocks, items, LcBlocks.EGO_RESEARCH_BENCH.get(), "smithing_table");
		station(blocks, items, LcBlocks.SPECIAL_ARCHIVE_TERMINAL.get(), "chiseled_bookshelf");
		station(blocks, items, LcBlocks.QLIPHOTH_SUPPRESSOR.get(), "lodestone");
		var window = LcBlocks.BLAST_OBSERVATION_WINDOW.get();
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(window,
				BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/glass")))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		items.accept(window.asItem(), ItemModelUtils.plainModel(Identifier.withDefaultNamespace("block/glass")));
		alarm(blocks, items);
		standardDoor(blocks, items, LcBlocks.HEAVY_BLAST_DOOR.get(), "large", "iron_block");
		standardDoor(blocks, items, LcBlocks.QLIPHOTH_ENERGY_GATE.get(), "large", "iron_block");
		standardDoor(blocks, items, LcBlocks.CUSTOM_DOOR_NODE.get(), "node", "observer");
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(LcBlocks.CONTAINMENT_GATE_PART.get())
				.with(PropertyDispatch.initial(ContainmentGatePartBlock.OPEN)
						.select(false, BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/iron_block")))
						.select(true, door("iron_door", "_bottom_left_open")))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		blocks.blockStateOutput.accept(new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return LcBlocks.AIRTIGHT_DOOR.get();
			}

			@Override
			public BlockStateModelDispatcher create() {
				var variants = new LinkedHashMap<String, BlockStateModel.Unbaked>();
				for (var lamp : AirtightDoorBlock.Lamp.values()) {
					String top = switch (lamp) {
						case STANDBY -> "warped_door";
						case WORKING -> "bamboo_door";
						case ALERT -> "crimson_door";
					};
					var definition = BlockModelGenerators.createDoor(block(),
							door("iron_door", "_bottom_left"), door("iron_door", "_bottom_left_open"),
							door("iron_door", "_bottom_right"), door("iron_door", "_bottom_right_open"),
							door(top, "_top_left"), door(top, "_top_left_open"),
							door(top, "_top_right"), door(top, "_top_right_open")).create();
					definition.simpleModels().orElseThrow().models().forEach((variant, model) ->
							variants.put(variant + ",lamp=" + lamp.getSerializedName(), model));
				}

				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(variants)),
						Optional.empty());
			}
		});

		item(items, LcItems.AIRTIGHT_DOOR.get(), "iron_door");
		item(items, LcItems.DORMANT_EGG.get(), "egg");
		item(items, LcItems.BORROWED_ABNORMALITY_TOOL.get(), "paper");
		item(items, LcItems.CONTAINMENT_ENCAPSULATOR.get(), "shears");
		item(items, LcItems.RELOCATION_SEALER.get(), "brush");
		item(items, LcItems.FACILITY_LINKER.get(), "compass_00");
		item(items, LcItems.ZAYIN_CATALYST.get(), "quartz");
		item(items, LcItems.TETH_CATALYST.get(), "copper_ingot");
		item(items, LcItems.HE_CATALYST.get(), "gold_ingot");
		item(items, LcItems.WAW_CATALYST.get(), "amethyst_shard");
		item(items, LcItems.ALEPH_CATALYST.get(), "nether_star");
		item(items, LcItems.REPRESSION_SUPPRESSOR.get(), "blaze_rod");
		item(items, LcItems.ANOMALY_TRACE_CARRIER.get(), "paper");
		item(items, LcItems.ECHO_SHARD.get(), "echo_shard");
	}

	private static void standardDoor(BlockModelGenerators blocks, ItemModelOutput items, Block block, String flag, String modern) {
		var legacy = BlockModelGenerators.createDoor(block,
				door("iron_door", "_bottom_left"), door("iron_door", "_bottom_left_open"),
				door("iron_door", "_bottom_right"), door("iron_door", "_bottom_right_open"),
				door("iron_door", "_top_left"), door("iron_door", "_top_left_open"),
				door("iron_door", "_top_right"), door("iron_door", "_top_right_open"));
		blocks.blockStateOutput.accept(new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return block;
			}

			@Override
			public BlockStateModelDispatcher create() {
				var variants = new LinkedHashMap<String, BlockStateModel.Unbaked>();
				legacy.create().simpleModels().orElseThrow().models().forEach((variant, model) -> {
					variants.put(variant + "," + flag + "=false", model);
					variants.put(variant + "," + flag + "=true", variant.contains("open=true") ? model
							: BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/" + modern)).toUnbaked());
				});
				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(variants)),
						Optional.empty());
			}
		});
		item(items, block.asItem(), "iron_door");
	}

	private static void alarm(BlockModelGenerators blocks, ItemModelOutput items) {
		var off = Identifier.withDefaultNamespace("block/redstone_lamp");
		var on = Identifier.withDefaultNamespace("block/redstone_lamp_on");
		blocks.blockStateOutput.accept(new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return LcBlocks.CONTAINMENT_ALARM_LAMP.get();
			}

			@Override
			public BlockStateModelDispatcher create() {
				var variants = Map.of("lit=false", BlockModelGenerators.plainVariant(off).toUnbaked(),
						"lit=true", BlockModelGenerators.plainVariant(on).toUnbaked());
				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(variants)),
						Optional.empty());
			}
		});
		items.accept(LcItems.CONTAINMENT_ALARM_LAMP.get(), ItemModelUtils.plainModel(off));
	}

	private static MultiVariant door(String door, String suffix) {
		return BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/" + door + suffix));
	}

	private static void station(BlockModelGenerators blocks, ItemModelOutput items, Block block, String modelName) {
		var model = Identifier.withDefaultNamespace("block/" + modelName);
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model)));
		items.accept(block.asItem(), ItemModelUtils.plainModel(model));
	}

	private static void item(ItemModelOutput output, Item item, String model) {
		output.accept(item, ItemModelUtils.plainModel(Identifier.withDefaultNamespace("item/" + model)));
	}
}
