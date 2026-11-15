package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.client.item.EgoEquipmentModelProperties;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public class EgoWeaponRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
	public EgoWeaponRenderer(String id, boolean hunting) {
		super(new WeaponModel<>(id, hunting));
		if (hunting) {
			withRenderLayer(new AutoGlowingGeoLayer<T, RenderData, GeoRenderState>(this) {
				@Override
				protected Identifier getTextureResource(GeoRenderState state) {
					return Lobecorp.id("geckolib/textures/equipment/item/weapon/red_eyes_tachi_glowmask.png");
				}

				@Override
				protected RenderType getRenderType(GeoRenderState state) {
					return state.getGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE) == ItemDisplayContext.GUI
							? null : super.getRenderType(state);
				}
			});
		}
	}

	@Override
	public void captureDefaultRenderState(T item, RenderData data, GeoRenderState state, float partialTick) {
		super.captureDefaultRenderState(item, data, state, partialTick);

		// 狩猎状态按本次渲染快照保存，避免共享渲染器串用穿戴者。
		var owner = data.itemOwner() == null ? null : data.itemOwner().asLivingEntity();
		state.addGeckolibData(EgoEquipmentModelProperties.RED_EYES_HUNTING,
				owner != null && owner.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING));
	}

	public static class WeaponModel<T extends Item & GeoAnimatable> extends GeoModel<T> {
		private final String name;
		private final boolean hunting;

		public WeaponModel(String id, boolean hunting) {
			name = id.endsWith("_weapon") ? id.substring(0, id.length() - 7) : id;
			this.hunting = hunting;
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			return Lobecorp.id("equipment/item/weapon/" + name);
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			if (name.equals("suspended_bell")) {
				return Identifier.withDefaultNamespace("textures/block/gold_block.png");
			}
			var active = hunting
					&& state.getOrDefaultGeckolibData(EgoEquipmentModelProperties.RED_EYES_HUNTING, false);
			return Lobecorp.id("geckolib/textures/equipment/item/weapon/" + name + (active ? "_hunting" : "") + ".png");
		}

		@Override
		public Identifier getAnimationResource(T item) {
			return Lobecorp.id("equipment/item/weapon/" + name);
		}
	}
}
