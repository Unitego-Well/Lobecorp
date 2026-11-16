package org.unitego.lobecorp.world.item.equipment.armor;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import org.unitego.lobecorp.client.item.equipment.EgoArmorRenderProvider;

import java.util.function.Consumer;

public class EgoArmorItem extends Item implements GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final String suit;
	private final ArmorType armorType;
	private final ArmorVisuals visuals;

	public EgoArmorItem(Properties properties, String suit, ArmorType type, ArmorVisuals visuals) {
		super(properties);
		this.suit = suit;
		this.armorType = type;
		this.visuals = visuals;
	}

	public String suit() {
		return suit;
	}

	public ArmorType armorType() {
		return armorType;
	}

	public ArmorVisuals visuals() {
		return visuals;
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
		if (visuals == ArmorVisuals.GEO) {
			consumer.accept(new EgoArmorRenderProvider(suit));
		}
	}
}
