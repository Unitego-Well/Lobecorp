package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.SpawnEggItems;

import java.util.function.BiConsumer;

public interface SpawnEggModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		ItemModelProvider.generateSpawnEggItem(itemModelOutput, SpawnEggItems.SWEEPER, modelOutput, "sweeper/");
		ItemModelProvider.generateSpawnEggItem(itemModelOutput, SpawnEggItems.THE_QUEEN_OF_HATRED, modelOutput, "the_queen_of_hatred/");
		ItemModelProvider.generateSpawnEggItem(itemModelOutput, SpawnEggItems.FRUIT_OF_UNDERSTANDING, modelOutput, "spawn_egg/");
		ItemModelProvider.generateSpawnEggItem(itemModelOutput, SpawnEggItems.GRANT_US_LOVE, modelOutput, "spawn_egg/");
		var trainingEgg = ModelTemplates.FLAT_ITEM.create(ItemModelProvider.getModelLocation(SpawnEggItems.TRAINING_RABBITS.get(), "", ""),
				TextureMapping.layer0(new Material(Identifier.withDefaultNamespace("item/egg"))), modelOutput);
		itemModelOutput.accept(SpawnEggItems.TRAINING_RABBITS.get(), ItemModelUtils.plainModel(trainingEgg));

	}
}
