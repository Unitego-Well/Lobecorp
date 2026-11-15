package org.unitego.lobecorp.world.item.equipment.armor;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import org.unitego.lobecorp.client.item.equipment.EgoArmorRenderProvider;
import org.unitego.lobecorp.registry.world.item.EgoEquipmentAssets;

import java.util.function.Consumer;

public class EgoArmorItem extends Item implements GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final String suit;
	private final ArmorType armorType;

	public EgoArmorItem(Properties properties, String suit, ArmorType type) {
		super(properties);
		this.suit = suit;
		this.armorType = type;
	}

	public String suit() {
		return suit;
	}

	public ArmorType armorType() {
		return armorType;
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
		if (EgoEquipmentAssets.GEO_ARMOR_SUITS.contains(suit)) {
			consumer.accept(new EgoArmorRenderProvider(suit));
		}
	}
}
