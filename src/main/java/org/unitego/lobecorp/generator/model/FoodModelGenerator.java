package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.FoodItems;
import org.unitego.lobecorp.registry.world.item.SpawnEggItems;

import java.util.function.BiConsumer;

public interface FoodModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		var canGui = ModelTemplates.FLAT_ITEM.create(ItemModelProvider.getModelLocation(FoodItems.CANNED_ENKEPHALIN.get(), "", "_gui"),
				TextureMapping.layer0(ItemModelProvider.getItemTexture(FoodItems.CANNED_ENKEPHALIN.get(), "", "_gui")), modelOutput);
		itemModelOutput.accept(FoodItems.CANNED_ENKEPHALIN.get(), ItemModelUtils.select(new DisplayContext(),
				ItemModelUtils.plainModel(Lobecorp.id("item/canned_enkephalin_3d")),
				ItemModelUtils.when(ItemDisplayContext.GUI, ItemModelUtils.plainModel(canGui))));
	}
}
