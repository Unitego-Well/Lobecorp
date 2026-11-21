package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;

import java.util.Set;
import java.util.function.BiConsumer;

public interface CurioModelGenerator {

	Set<DeferredItem<?>> ICONS = Set.of(
			EgoCuriosItems.SYRINX,
			EgoCuriosItems.SOLEMN_LAMENT,
			EgoCuriosItems.PARADISE_LOST,
			EgoCuriosItems.MAGIC_BULLET,
			EgoCuriosItems.IN_THE_NAME_OF_LOVE_AND_HATE,
			EgoCuriosItems.COMPREHENSION_BACK
	);

	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		EgoCuriosItems.REGISTER.getEntries().forEach(entry -> {
			if (!ICONS.contains(entry)) {
				itemModelOutput.accept(entry.get(), ItemModelUtils.plainModel(MissingCuboidModel.LOCATION));
				return;
			}
			var icon = Lobecorp.id("item/curio/" + entry.getId().getPath());
			var model = ModelTemplates.FLAT_ITEM.create(icon, TextureMapping.layer0(new Material(icon)), modelOutput);
			itemModelOutput.accept(entry.get(), ItemModelUtils.plainModel(model));
		});
	}
}
