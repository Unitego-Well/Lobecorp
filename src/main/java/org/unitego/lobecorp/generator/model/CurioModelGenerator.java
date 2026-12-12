package org.unitego.lobecorp.generator.model;

import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;

import java.util.function.BiConsumer;

public interface CurioModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		EgoCuriosItems.REGISTER.getEntries().forEach(entry -> ItemModelProvider.generateFlatItem(
				itemModelOutput, entry.get(), modelOutput, "curio/", "", "curio/", "", ModelTemplates.FLAT_ITEM));
	}
}
