package org.unitego.lobecorp.client.entity.ordeal.violet.renderer;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.conductor.render.ConductorGeoOutlineLayer;
import org.unitego.lobecorp.client.render.layer.AutoGlowingRenderLayer;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;

public class VioletOrdealRenderer<T extends PathfinderMob & GeoEntity> extends GeoEntityRenderer<@NonNull T, LivingEntityRenderState> {
	private static final int GLOW_PERIOD_TICKS = 200;

	public VioletOrdealRenderer(EntityRendererProvider.Context context, GeoModel<@NonNull T> model) {
		this(context, model, false);
	}

	private VioletOrdealRenderer(EntityRendererProvider.Context context, GeoModel<@NonNull T> model, boolean glowing) {
		super(context, model);
		if (glowing) {
			withRenderLayer(new AutoGlowingRenderLayer<>(this, LcDataTickets.VIOLET_ORDEAL_GLOW_STRENGTH));
		}

		withRenderLayer(new ConductorGeoOutlineLayer<>(this));
	}

	public static <T extends PathfinderMob & GeoEntity> VioletOrdealRenderer<T> withGlow(
			EntityRendererProvider.Context context, GeoModel<@NonNull T> model) {
		return new VioletOrdealRenderer<>(context, model, true);
	}

	@Override
	public void addRenderData(T animatable, @Nullable Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
		float phase = (animatable.level().getGameTime() % GLOW_PERIOD_TICKS + partialTick) * Mth.TWO_PI / GLOW_PERIOD_TICKS;
		float strength = (1.0F + 0.2F * Mth.sin(phase)) / 1.2F;
		renderState.addGeckolibData(LcDataTickets.VIOLET_ORDEAL_GLOW_STRENGTH, strength);
	}
}
