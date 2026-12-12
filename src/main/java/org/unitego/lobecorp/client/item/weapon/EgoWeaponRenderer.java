package org.unitego.lobecorp.client.item.weapon;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.particle.weapon.SolemnMuzzleParticles;
import org.unitego.lobecorp.world.entity.skill.weapon.SolemnLamentSkill;
import org.unitego.lobecorp.registry.client.item.EgoWeaponModelProperties;

public class EgoWeaponRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
	public EgoWeaponRenderer(GeoModel<T> model) {
		super(model);
	}

	@Override
	public void captureDefaultRenderState(T item, RenderData data, GeoRenderState state, float partialTick) {
		super.captureDefaultRenderState(item, data, state, partialTick);

		var owner = data.itemOwner() == null ? null : data.itemOwner().asLivingEntity();
		if (owner instanceof Player player && SolemnLamentSkill.matches(data.itemStack())) {
			state.addGeckolibData(EgoWeaponModelProperties.SOLEMN_SHOOTER, player);
		}
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) {
		super.adjustRenderPose(pass);
		var shooter = pass.renderState().getGeckolibData(EgoWeaponModelProperties.SOLEMN_SHOOTER);
		if (shooter != null) {
			SolemnMuzzleParticles.capture(shooter, pass);
		}
	}

	public static class WeaponModel<T extends Item & GeoAnimatable> extends GeoModel<T> {
		private final String name;

		public WeaponModel(String id) {
			name = id;
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			return Lobecorp.id("weapon/" + name);
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			return Lobecorp.id("geckolib/textures/weapon/" + name + ".png");
		}

		@Override
		public Identifier getAnimationResource(T item) {
			return Lobecorp.id("weapon/" + name);
		}
	}
}
