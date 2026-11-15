package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoArmorRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class EgoArmorRenderProvider implements GeoRenderProvider {
	private final EgoArmorRenderer renderer;

	public EgoArmorRenderProvider(String suit) {
		renderer = new EgoArmorRenderer(suit);
	}

	@Override
	public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack stack, EquipmentSlot slot) {
		return renderer;
	}
}
