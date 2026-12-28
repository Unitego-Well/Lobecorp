package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;

import java.util.function.BiConsumer;

public interface ArmorModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		for (var suit : EgoArmorItems.SUITS.values()) {
			var item = suit.item().get();
			var appearance = suit.spec().appearance();
			var icon = appearance == null ? ItemModelProvider.getItemTexture(item, "armor/", "")
					: new Material(appearance.icon());
			var model = ModelTemplates.FLAT_ITEM.create(ItemModelProvider.getModelLocation(item, "armor/", ""),
					TextureMapping.layer0(icon), modelOutput);
			itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
		}
	}
}
