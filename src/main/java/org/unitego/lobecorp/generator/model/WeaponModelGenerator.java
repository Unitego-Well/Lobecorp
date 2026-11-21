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
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.weapon.RedEyesHuntingProperty;
import org.unitego.lobecorp.world.item.component.weapon.WeaponVisuals;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.TestItems;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.function.BiConsumer;

public interface WeaponModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
		itemModelOutput.accept(TestItems.SUSPENDED_BELL.get(),
				ItemModelUtils.specialModel(WeaponVisuals.specialItemModel(TestItems.SUSPENDED_BELL.getId()),
						new GeckolibItemSpecialRenderer.Unbaked<>()));

		EgoWeaponItems.REGISTER.getEntries().forEach(entry -> {
			var weapon = (IEgoWeapon) entry.get();
			var id = entry.getId().getPath();
			ItemModel.Unbaked guiModel = ItemModelUtils.plainModel(MissingCuboidModel.LOCATION);
			if (weapon.visuals().icon()) {
				var icon = Lobecorp.id(WeaponVisuals.ITEM_MODEL_PREFIX + id);
				var model = ModelTemplates.FLAT_HANDHELD_ITEM.create(icon,
						TextureMapping.layer0(new Material(icon)), modelOutput);
				guiModel = ItemModelUtils.plainModel(model);
			}
			if (weapon.visuals().huntingVariant()) {
				var huntingModel = ModelTemplates.FLAT_HANDHELD_ITEM.create(
						Lobecorp.id(WeaponVisuals.ITEM_MODEL_PREFIX + "red_eyes_tachi_hunting_weapon"),
						TextureMapping.layer0(new Material(Lobecorp.id(WeaponVisuals.ITEM_MODEL_PREFIX + "red_eyes_tachi_hunting_weapon"))),
						modelOutput);
				guiModel = ItemModelUtils.conditional(
						new RedEyesHuntingProperty(),
						ItemModelUtils.plainModel(huntingModel), guiModel);
			}
			if (weapon.visuals().geo()) {
				var geoModel = ItemModelUtils.specialModel(WeaponVisuals.specialItemModel(entry.getId()),
						new GeckolibItemSpecialRenderer.Unbaked<>());
				itemModelOutput.accept(entry.get(), weapon.visuals().icon()
						? ItemModelUtils.select(new DisplayContext(), geoModel, ItemModelUtils.when(ItemDisplayContext.GUI, guiModel))
						: geoModel);
			} else {
				itemModelOutput.accept(entry.get(), guiModel);
			}
		});
	}
}
