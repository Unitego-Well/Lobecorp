package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.component.equipment.WeaponVisuals;

public class EgoWeaponRenderProvider implements GeoRenderProvider {
	private final GeoItemRenderer<?> renderer;

	public EgoWeaponRenderProvider(String id, WeaponVisuals visuals) {
		renderer = new EgoWeaponRenderer<>(id, visuals);
	}

	public static GeoRenderProvider create(EgoWeaponItem item) {
		return new EgoWeaponRenderProvider(BuiltInRegistries.ITEM.getKey(item).getPath(), item.visuals());
	}

	@Override
	public GeoItemRenderer<?> getGeoItemRenderer() {
		return renderer;
	}
}
