package org.unitego.lobecorp.generator.model;

import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.weapon.RedEyesHuntingProperty;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.TestItems;
import org.unitego.lobecorp.util.resource.BuiltinAssetUtil;

import java.util.function.BiConsumer;

public interface WeaponModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		var redEyes = EgoWeaponItems.RED_EYES_TACHI.get();
		for (var entry : EgoWeaponItems.REGISTER.getEntries()) {
			if (entry.get() != redEyes) {
				generateWeapon(itemModelOutput, modelOutput, entry.get());
			}
		}
		generateWeapon(itemModelOutput, modelOutput, TestItems.SUSPENDED_BELL.get());
		generateRedEyes(itemModelOutput, modelOutput, redEyes);
	}

	private static void generateWeapon(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput,
	                                   Item item) {
		var icon = ItemModelProvider.createFlatItemModel(modelOutput, item, "weapon/", "", ModelTemplates.FLAT_HANDHELD_ITEM);
		itemModelOutput.accept(item, withDisplayTransforms(item, ItemModelUtils.plainModel(icon)));
	}

	private static void generateRedEyes(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput,
	                                    Item item) {
		var icon = ItemModelProvider.createFlatItemModel(modelOutput, item, "weapon/", "", ModelTemplates.FLAT_HANDHELD_ITEM);
		var huntingIcon = Lobecorp.id("item/weapon/red_eyes_tachi_hunting_weapon");
		var hunting = ModelTemplates.FLAT_HANDHELD_ITEM.create(huntingIcon,
				TextureMapping.layer0(new Material(huntingIcon)), modelOutput);
		var gui = ItemModelUtils.conditional(new RedEyesHuntingProperty(), ItemModelUtils.plainModel(hunting),
				ItemModelUtils.plainModel(icon));
		itemModelOutput.accept(item, withDisplayTransforms(item, gui));
	}

	private static ItemModel.Unbaked withDisplayTransforms(Item item, ItemModel.Unbaked gui) {
		var transform = ItemModelProvider.getModelLocation(item, "weapon/", "_special");
		if (!BuiltinAssetUtil.exists(transform.withPath(path -> "models/" + path + ".json"))) {
			return gui;
		}
		var geo = ItemModelUtils.specialModel(transform, new GeckolibItemSpecialRenderer.Unbaked<>());
		return ItemModelUtils.select(new DisplayContext(), geo, ItemModelUtils.when(ItemDisplayContext.GUI, gui));
	}
}
