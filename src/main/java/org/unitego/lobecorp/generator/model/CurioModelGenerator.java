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

import java.util.Set;
import java.util.function.BiConsumer;

public interface CurioModelGenerator {

	Set<String> SYRINX_CURIOS = Set.of(
			"syrinx_curios",
			"solemn_lament_curios",
			"paradise_lost_curios",
			"magic_bullet_curios",
			"in_the_name_of_love_and_hate_curios",
			"comprehension_back_curios"
	);

	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		BiConsumer<Identifier, ModelInstance> modelOutput1 = models.modelOutput;
		EgoCuriosItems.REGISTER.getEntries().forEach(entry -> {
			String id = entry.getId().getPath();
			var texture = SYRINX_CURIOS.contains(id) ?
					Lobecorp.id("item/curio/" + id) :
					Identifier.withDefaultNamespace("item/amethyst_shard");
			var model = ModelTemplates.FLAT_ITEM.create(Lobecorp.id("item/curio/" + id),
					TextureMapping.layer0(new Material(texture)), modelOutput1);
			itemModelOutput.accept(entry.get(), ItemModelUtils.plainModel(model));
		});
	}
}
