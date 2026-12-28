package org.unitego.lobecorp.generator.model;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.registries.BuiltInRegistries;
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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class ContainmentModelGenerator {
	public static void generate(BlockModelGenerators blocks, ItemModelOutput items) {
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(block("containment_core"),
				BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/iron_block"))));
		items.accept(item("containment_core"),
				ItemModelUtils.plainModel(Identifier.withDefaultNamespace("block/iron_block")));
		station(blocks, items, block("work_terminal"), "observer");
		station(blocks, items, block("facility_console"), "iron_block");
		station(blocks, items, block("ego_research_bench"), "smithing_table");
		station(blocks, items, block("special_archive_terminal"), "chiseled_bookshelf");
		station(blocks, items, block("qliphoth_suppressor"), "lodestone");
		var window = block("blast_observation_window");
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(window,
				BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/glass")))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		items.accept(window.asItem(), ItemModelUtils.plainModel(Identifier.withDefaultNamespace("block/glass")));
		alarm(blocks, items);
		standardDoor(blocks, items, block("heavy_blast_door"), "large", "iron_block");
		standardDoor(blocks, items, block("qliphoth_energy_gate"), "large", "iron_block");
		standardDoor(blocks, items, block("custom_door_node"), "node", "observer");
		blocks.blockStateOutput.accept(MultiVariantGenerator.dispatch(block("containment_gate_part"))
				.with(PropertyDispatch.initial(BlockStateProperties.OPEN)
						.select(false, BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/iron_block")))
						.select(true, door("iron_door", "_bottom_left_open")))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		blocks.blockStateOutput.accept(new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return ContainmentModelGenerator.block("airtight_door");
			}

			@Override
			public BlockStateModelDispatcher create() {
				var variants = new LinkedHashMap<String, BlockStateModel.Unbaked>();
				for (var lamp : java.util.List.of("standby", "working", "alert")) {
					String top = switch (lamp) {
						case "standby" -> "warped_door";
						case "working" -> "bamboo_door";
						case "alert" -> "crimson_door";
						default -> throw new IllegalStateException(lamp);
					};
					var definition = BlockModelGenerators.createDoor(block(),
							door("iron_door", "_bottom_left"), door("iron_door", "_bottom_left_open"),
							door("iron_door", "_bottom_right"), door("iron_door", "_bottom_right_open"),
							door(top, "_top_left"), door(top, "_top_left_open"),
							door(top, "_top_right"), door(top, "_top_right_open")).create();
					definition.simpleModels().orElseThrow().models().forEach((variant, model) ->
							variants.put(variant + ",lamp=" + lamp, model));
				}

				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(variants)),
						Optional.empty());
			}
		});

		item(items, item("airtight_door"), "iron_door");
		item(items, item("dormant_egg"), "egg");
		item(items, item("borrowed_abnormality_tool"), "paper");
		item(items, item("containment_encapsulator"), "shears");
		item(items, item("relocation_sealer"), "brush");
		item(items, item("facility_linker"), "compass_00");
		item(items, item("awakening_catalyst_zayin"), "quartz");
		item(items, item("awakening_catalyst_teth"), "copper_ingot");
		item(items, item("awakening_catalyst_he"), "gold_ingot");
		item(items, item("awakening_catalyst_waw"), "amethyst_shard");
		item(items, item("awakening_catalyst_aleph"), "nether_star");
		item(items, item("repression_suppressor"), "blaze_rod");
		item(items, item("anomaly_trace_carrier"), "paper");
		item(items, item("echo_shard"), "echo_shard");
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
				return ContainmentModelGenerator.block("containment_alarm_lamp");
			}

			@Override
			public BlockStateModelDispatcher create() {
				var variants = Map.of("lit=false", BlockModelGenerators.plainVariant(off).toUnbaked(),
						"lit=true", BlockModelGenerators.plainVariant(on).toUnbaked());
				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(variants)),
						Optional.empty());
			}
		});
		items.accept(item("containment_alarm_lamp"), ItemModelUtils.plainModel(off));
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

	private static Block block(String path) {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("containment", path)).orElseThrow();
	}

	private static Item item(String path) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("containment", path)).orElseThrow();
	}
}
