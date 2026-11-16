package org.unitego.lobecorp.client.entity.ordeal.violet.renderer;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.PathfinderMob;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.client.conductor.render.ConductorGeoOutlineLayer;
import org.unitego.lobecorp.client.renderer.AutoGlowingRenderLayer;

public class VioletOrdealRenderer<T extends PathfinderMob & GeoEntity> extends GeoEntityRenderer<@NonNull T, LivingEntityRenderState> {
	public VioletOrdealRenderer(EntityRendererProvider.Context context, GeoModel<@NonNull T> model) {
		this(context, model, false);
	}

	private VioletOrdealRenderer(EntityRendererProvider.Context context, GeoModel<@NonNull T> model, boolean glowing) {
		super(context, model);
		if (glowing) {
			withRenderLayer(new AutoGlowingRenderLayer<>(this, 1.0F));
		}

		withRenderLayer(new ConductorGeoOutlineLayer<>(this));
	}

	public static <T extends PathfinderMob & GeoEntity> VioletOrdealRenderer<T> withGlow(
			EntityRendererProvider.Context context, GeoModel<@NonNull T> model) {
		return new VioletOrdealRenderer<>(context, model, true);
	}
}
