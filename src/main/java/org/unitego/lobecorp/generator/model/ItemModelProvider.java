package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.*;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.item.spawn.LcSpawnEggItem;

import java.util.function.BiConsumer;

public class ItemModelProvider extends ModelProvider {
	public ItemModelProvider(PackOutput output) {
		super(output, Lobecorp.NAMESPACE);
	}

	public static Identifier getModelLocation(Item item, String prefix, String suffix) {
		Identifier key = BuiltInRegistries.ITEM.getKey(item);
		return key.withPath(path -> "item/" + prefix + path + suffix);
	}

	public static Material getItemTexture(Item item, String prefix, String suffix) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return new Material(id.withPath(path -> "item/" + prefix + path + suffix));
	}

	public static void generateSpawnEggItem(ItemModelOutput itemModelOutput, DeferredItem<LcSpawnEggItem> grantUsLove, BiConsumer<Identifier, ModelInstance> modelOutput, String texturePrefix) {
		generateFlatItem(itemModelOutput, grantUsLove.get(), modelOutput, "", "", texturePrefix, "", ModelTemplates.FLAT_ITEM);
	}

	public static void generateFlatItem(ItemModelOutput itemModelOutput, Item item, BiConsumer<Identifier, ModelInstance> modelOutput,
	                                    String prefix, String suffix, String texturePrefix, String textureSuffix, ModelTemplate template) {
		itemModelOutput.accept(item, ItemModelUtils.plainModel(createFlatItemModel(modelOutput, item, prefix, suffix, texturePrefix, textureSuffix, template)));
	}

	public static Identifier createFlatItemModel(BiConsumer<Identifier, ModelInstance> modelOutput, Item item,
	                                             String prefix, String suffix, ModelTemplate template) {
		return template.create(getModelLocation(item, prefix, suffix),
				TextureMapping.layer0(getItemTexture(item, prefix, suffix)), modelOutput);
	}

	public static Identifier createFlatItemModel(BiConsumer<Identifier, ModelInstance> modelOutput, Item item,
	                                             String prefix, String suffix, String texturePrefix, String textureSuffix,
	                                             ModelTemplate template) {
		return template.create(getModelLocation(item, prefix, suffix),
				TextureMapping.layer0(getItemTexture(item, texturePrefix, textureSuffix)), modelOutput);
	}

	@Override
	protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
		ItemModelOutput itemModelOutput = itemModels.itemModelOutput;
		BiConsumer<Identifier, ModelInstance> modelOutput = itemModels.modelOutput;
		ArmorModelGenerator.generate(itemModelOutput, modelOutput);
		WeaponModelGenerator.generate(itemModelOutput, modelOutput);
		CurioModelGenerator.generate(itemModelOutput, modelOutput);
		FoodModelGenerator.generate(itemModelOutput, itemModels, modelOutput);
		WarpModelGenerator.generate(itemModelOutput, itemModels, modelOutput);
		SpawnEggModelGenerator.generate(itemModelOutput, itemModels, modelOutput);
		ContainmentModelGenerator.generate(blockModels, itemModelOutput);
	}
}
