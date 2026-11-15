package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;

public class EgoWeaponRenderProvider implements GeoRenderProvider {
	private final GeoItemRenderer<?> renderer;

	public EgoWeaponRenderProvider(String id, boolean hunting) {
		renderer = new EgoWeaponRenderer<>(id, hunting);
	}

	public static GeoRenderProvider create(EgoWeaponItem item) {
		return new EgoWeaponRenderProvider(BuiltInRegistries.ITEM.getKey(item).getPath(), item.visuals().huntingVariant());
	}

	@Override
	public GeoItemRenderer<?> getGeoItemRenderer() {
		return renderer;
	}
}
