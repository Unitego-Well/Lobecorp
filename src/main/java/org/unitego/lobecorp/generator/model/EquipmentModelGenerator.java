package org.unitego.lobecorp.generator.model;

import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.equipment.RedEyesHuntingProperty;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.world.item.equipment.armor.ArmorVisuals;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.TestItems;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.function.BiConsumer;

public interface EquipmentModelGenerator {
	static void generate(ItemModelOutput itemModelOutput, ItemModelGenerators models, BiConsumer<Identifier, ModelInstance> modelOutput) {
		itemModelOutput.accept(TestItems.SUSPENDED_BELL.get(),
				ItemModelUtils.specialModel(Lobecorp.id("item/equipment/suspended_bell_weapon_special"),
						new GeckolibItemSpecialRenderer.Unbaked<>()));

		EgoWeaponItems.REGISTER.getEntries().forEach(entry -> {
			var weapon = (IEgoWeapon) entry.get();
			var id = entry.getId().getPath();
			var texture = weapon.visuals().icon()
					? Lobecorp.id("item/weapon/" + id)
					: Identifier.withDefaultNamespace("item/iron_sword");
			var model = ModelTemplates.FLAT_HANDHELD_ITEM.create(Lobecorp.id("item/equipment/" + id),
					TextureMapping.layer0(new Material(texture)), modelOutput);
			ItemModel.Unbaked guiModel = ItemModelUtils.plainModel(model);
			if (weapon.visuals().huntingVariant()) {
				var huntingModel = ModelTemplates.FLAT_HANDHELD_ITEM.create(
						Lobecorp.id("item/equipment/red_eyes_tachi_hunting_weapon"),
						TextureMapping.layer0(new Material(Lobecorp.id("item/weapon/red_eyes_tachi_hunting_weapon"))),
						modelOutput);
				guiModel = ItemModelUtils.conditional(
						new RedEyesHuntingProperty(),
						ItemModelUtils.plainModel(huntingModel), guiModel);
			}
			if (weapon.visuals().geo()) {
				var geoModel = ItemModelUtils.specialModel(Lobecorp.id("item/equipment/" + id + "_special"),
						new GeckolibItemSpecialRenderer.Unbaked<>());
				itemModelOutput.accept(entry.get(), weapon.visuals().icon()
						? ItemModelUtils.select(new DisplayContext(), geoModel, ItemModelUtils.when(ItemDisplayContext.GUI, guiModel))
						: geoModel);
			} else {
				itemModelOutput.accept(entry.get(), guiModel);
			}
		});

		EgoArmorItems.REGISTER.getEntries().forEach(entry -> {
			var id = entry.getId().getPath();
			var armor = (EgoArmorItem) entry.get();
			var texture = armor.visuals() == ArmorVisuals.GEO
					? Lobecorp.id("item/armor/" + id)
					: Identifier.withDefaultNamespace("item/iron_" + armor.armorType().getName());
			var model = ModelTemplates.FLAT_ITEM.create(Lobecorp.id("item/equipment/" + id),
					TextureMapping.layer0(new Material(texture)), modelOutput);
			itemModelOutput.accept(entry.get(), ItemModelUtils.plainModel(model));
		});
	}
}
