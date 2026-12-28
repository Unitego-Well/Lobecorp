package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.WarpItems;

import java.util.function.BiConsumer;

public interface WarpModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		itemModelOutput.accept(WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath("containment", "item/warp_anchor")));
	}
}
