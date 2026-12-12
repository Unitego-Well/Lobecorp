package org.unitego.lobecorp.client.item.weapon;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;

public class RedEyesTachiRenderer extends EgoWeaponRenderer<EgoWeaponItem> {
	private static final DataTicket<Boolean> HUNTING = DataTicket.create("lobecorp:red_eyes_hunting", Boolean.class);

	public RedEyesTachiRenderer(String id) {
		super(new WeaponModel<>(id) {
			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return state.getOrDefaultGeckolibData(HUNTING, false)
						? Lobecorp.id("geckolib/textures/weapon/" + id + "_hunting.png")
						: super.getTextureResource(state);
			}
		});
		withRenderLayer(new AutoGlowingGeoLayer<EgoWeaponItem, RenderData, GeoRenderState>(this) {
			@Override
			protected Identifier getTextureResource(GeoRenderState state) {
				return Lobecorp.id("geckolib/textures/weapon/" + id + "_glowmask.png");
			}

			@Override
			protected RenderType getRenderType(GeoRenderState state) {
				return state.getGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE) == ItemDisplayContext.GUI
						? null : super.getRenderType(state);
			}
		});
	}

	@Override
	public void captureDefaultRenderState(EgoWeaponItem item, RenderData data, GeoRenderState state, float partialTick) {
		super.captureDefaultRenderState(item, data, state, partialTick);
		var owner = data.itemOwner() == null ? null : data.itemOwner().asLivingEntity();
		state.addGeckolibData(HUNTING,
				owner != null && owner.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING));
	}
}
