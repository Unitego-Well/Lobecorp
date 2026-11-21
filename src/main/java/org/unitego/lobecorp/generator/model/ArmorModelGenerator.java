package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;

import java.util.function.BiConsumer;

public interface ArmorModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		EgoArmorItems.REGISTER.getEntries().forEach(entry -> {
			var armor = (EgoArmorItem) entry.get();
			if (!armor.visuals().icon()) {
				itemModelOutput.accept(armor, ItemModelUtils.plainModel(MissingCuboidModel.LOCATION));
				return;
			}
			var icon = Lobecorp.id("item/armor/" + entry.getId().getPath());
			var model = ModelTemplates.FLAT_ITEM.create(icon, TextureMapping.layer0(new Material(icon)), modelOutput);
			itemModelOutput.accept(entry.get(), ItemModelUtils.plainModel(model));
		});
	}
}
