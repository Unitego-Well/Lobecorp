package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems.Suit;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;

import java.util.function.BiConsumer;

public interface ArmorModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		EgoArmorItems.REGISTER.getEntries().forEach(entry -> ItemModelProvider.generateFlatItem(
				itemModelOutput, entry.get(), modelOutput, "armor/", "", "armor/", "", ModelTemplates.FLAT_ITEM));
		for (var entry : EgoArmorItems.SUITS.getEntries()) {
			if (!(entry.get() instanceof EgoArmorSuitItem item)) {
				continue;
			}
			var icon = item.spec().appearance() != null && item.spec().synergySuit() instanceof Suit suit
					? ItemModelProvider.getItemTexture(suit.chestplate().get(), "armor/", "")
					: new Material(Identifier.withDefaultNamespace("item/iron_chestplate"));
			var model = ModelTemplates.FLAT_ITEM.create(ItemModelProvider.getModelLocation(item, "armor/", ""),
					TextureMapping.layer0(icon), modelOutput);
			itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
		}
	}
}
