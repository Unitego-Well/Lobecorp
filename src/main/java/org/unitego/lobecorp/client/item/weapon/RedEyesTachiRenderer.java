package org.unitego.lobecorp.client.item.weapon;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public class RedEyesTachiRenderer<T extends Item & GeoAnimatable> extends EgoWeaponRenderer<T> {
	private static final DataTicket<Boolean> HUNTING = DataTicket.create("lobecorp:red_eyes_hunting", Boolean.class);

	public RedEyesTachiRenderer(Identifier id) {
		super(new WeaponModel<>(id) {
			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return state.getOrDefaultGeckolibData(HUNTING, false)
						? Lobecorp.id("geckolib/textures/weapon/" + id.getPath() + "_hunting.png")
						: super.getTextureResource(state);
			}
		});
		withRenderLayer(new AutoGlowingGeoLayer<T, RenderData, GeoRenderState>(this) {
			@Override
			protected Identifier getTextureResource(GeoRenderState state) {
				return Lobecorp.id("geckolib/textures/weapon/" + id.getPath() + "_glowmask.png");
			}

			@Override
			protected RenderType getRenderType(GeoRenderState state) {
				return state.getGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE) == ItemDisplayContext.GUI
						? null : super.getRenderType(state);
			}
		});
	}

	@Override
	public void captureDefaultRenderState(T item, RenderData data, GeoRenderState state, float partialTick) {
		super.captureDefaultRenderState(item, data, state, partialTick);
		var owner = data.itemOwner() == null ? null : data.itemOwner().asLivingEntity();
		state.addGeckolibData(HUNTING,
				owner != null && owner.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING));
	}
}
