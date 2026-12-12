package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.WarpItems;

import java.util.Set;
import java.util.function.BiConsumer;

public interface WarpModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		var anchorModel = ModelTemplates.FLAT_ITEM.create(ItemModelProvider.getModelLocation(WarpItems.WARP_ANCHOR.get(), "", ""),
				TextureMapping.layer0(ItemModelProvider.getItemTexture(WarpItems.WARP_ANCHOR.get(), "", "")), modelOutput);
		itemModelOutput.accept(WarpItems.WARP_ANCHOR.get(), ItemModelUtils.plainModel(anchorModel));
		itemModelOutput.accept(WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.get(), ItemModelUtils.plainModel(anchorModel));
	}
}
