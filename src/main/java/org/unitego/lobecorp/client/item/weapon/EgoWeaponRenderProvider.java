package org.unitego.lobecorp.client.item.weapon;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.world.item.equipment.weapon.SuspendedBellItem;

public class EgoWeaponRenderProvider implements GeoRenderProvider {
	private final GeoItemRenderer<?> renderer;

	private EgoWeaponRenderProvider(GeoItemRenderer<?> renderer) {
		this.renderer = renderer;
	}

	public static <T extends Item & GeoAnimatable> GeoRenderProvider create(Item item) {
		var id = BuiltInRegistries.ITEM.getKey(item);
		if (item == EgoWeaponItems.RED_EYES_TACHI.get()) {
			return new EgoWeaponRenderProvider(new RedEyesTachiRenderer<T>(id));
		}
		if (item instanceof SuspendedBellItem) {
			return new EgoWeaponRenderProvider(new EgoWeaponRenderer<SuspendedBellItem>(new EgoWeaponRenderer.WeaponModel<>(id) {
				@Override
				public Identifier getTextureResource(GeoRenderState state) {
					return Identifier.withDefaultNamespace("textures/block/gold_block.png");
				}
			}));
		}
		return new EgoWeaponRenderProvider(new EgoWeaponRenderer<T>(new EgoWeaponRenderer.WeaponModel<>(id)));
	}

	@Override
	public GeoItemRenderer<?> getGeoItemRenderer() {
		return renderer;
	}
}
