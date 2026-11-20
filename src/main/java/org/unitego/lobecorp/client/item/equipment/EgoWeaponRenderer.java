package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.particle.equipment.SolemnMuzzleParticles;
import org.unitego.lobecorp.world.entity.skill.equipment.SolemnLamentSkill;
import org.unitego.lobecorp.registry.client.item.EgoEquipmentModelProperties;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;
import org.unitego.lobecorp.world.item.component.equipment.WeaponVisuals;

public class EgoWeaponRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
	public EgoWeaponRenderer(String id, WeaponVisuals visuals) {
		super(new WeaponModel<>(id, visuals));
		if (visuals.huntingVariant()) {
			withRenderLayer(new AutoGlowingGeoLayer<T, RenderData, GeoRenderState>(this) {
				@Override
				protected Identifier getTextureResource(GeoRenderState state) {
						return Lobecorp.id(WeaponVisuals.HUNTING_GLOWMASK);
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
		if (owner instanceof Player player && SolemnLamentSkill.matches(data.itemStack())) {
			state.addGeckolibData(EgoEquipmentModelProperties.SOLEMN_SHOOTER, player);
		}
		state.addGeckolibData(EgoEquipmentModelProperties.RED_EYES_HUNTING,
				owner != null && owner.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING));
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) {
		super.adjustRenderPose(pass);
		var shooter = pass.renderState().getGeckolibData(EgoEquipmentModelProperties.SOLEMN_SHOOTER);
		if (shooter != null) {
			SolemnMuzzleParticles.capture(shooter, pass);
		}
	}

	public static class WeaponModel<T extends Item & GeoAnimatable> extends GeoModel<T> {
		private final String name;
		private final WeaponVisuals visuals;

		public WeaponModel(String id, WeaponVisuals visuals) {
			name = id.endsWith("_weapon") ? id.substring(0, id.length() - 7) : id;
			this.visuals = visuals;
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			return Lobecorp.id(WeaponVisuals.WEAPON_MODEL_PREFIX + name);
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			if (visuals.textureOverride().isPresent()) {
				return visuals.textureOverride().get();
			}
			var active = visuals.huntingVariant()
					&& state.getOrDefaultGeckolibData(EgoEquipmentModelProperties.RED_EYES_HUNTING, false);
			return Lobecorp.id(WeaponVisuals.WEAPON_TEXTURE_PREFIX + name
					+ (active ? WeaponVisuals.HUNTING_TEXTURE_SUFFIX : "") + WeaponVisuals.WEAPON_TEXTURE_SUFFIX);
		}

		@Override
		public Identifier getAnimationResource(T item) {
			return Lobecorp.id(WeaponVisuals.WEAPON_MODEL_PREFIX + name);
		}
	}
}
