package org.unitego.lobecorp.world.item.equipment.armor;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.armor.EgoArmorRenderProvider;

import java.util.function.Consumer;

public class EgoArmorItem extends Item implements GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final String suit;
	private final ArmorType armorType;
	private final Component suitName;

	public EgoArmorItem(Properties properties, String suit, ArmorType type) {
		this(properties, suit, type, Component.literal(suit));
	}

	public EgoArmorItem(Properties properties, String suit, ArmorType type, Component suitName) {
		super(properties.component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
				.setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
				.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Lobecorp.id("ego")))
				.build()));
		this.suit = suit;
		this.armorType = type;
		this.suitName = suitName;
	}

	public String suit() {
		return suit;
	}

	public Component suitName() {
		return suitName;
	}

	public ArmorType armorType() {
		return armorType;
	}

	public static Identifier modifierId(ArmorType type) {
		return Lobecorp.id("ego_armor/" + type.getName());
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		consumer.accept(EgoArmorRenderProvider.forSuit(suit));
	}
}
