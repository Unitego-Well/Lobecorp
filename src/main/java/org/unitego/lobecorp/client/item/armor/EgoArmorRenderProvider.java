package org.unitego.lobecorp.client.item.armor;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoArmorRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;

import java.util.Map;

public class EgoArmorRenderProvider implements GeoRenderProvider {
	private static final Map<String, GeoRenderProvider> MODELS = Map.of(
			EgoArmorItems.IN_THE_NAME_OF_LOVE_AND_HATE_CHESTPLATE.get().suit(), new EgoArmorRenderProvider("in_the_name_of_love_and_hate"),
			EgoArmorItems.MAGIC_BULLET_CHESTPLATE.get().suit(), new EgoArmorRenderProvider("magic_bullet"));
	private final EgoArmorRenderer renderer;

	private EgoArmorRenderProvider(String suit) {
		renderer = new EgoArmorRenderer(suit);
	}

	public static GeoRenderProvider forSuit(String suit) {
		return MODELS.getOrDefault(suit, GeoRenderProvider.DEFAULT);
	}

	@Override
	public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack stack, EquipmentSlot slot) {
		return renderer;
	}
}
