package org.unitego.lobecorp.client.entity.abnormalitie;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import org.unitego.lobecorp.world.containment.StandInAppearance;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;

import java.util.Map;
import java.util.WeakHashMap;

public final class StandInAbnormalityRenderer extends EntityRenderer<StandInAbnormalityEntity, StandInAbnormalityRenderer.State> {
	private final Map<StandInAbnormalityEntity, Appearance> appearances = new WeakHashMap<>();
	public StandInAbnormalityRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	protected boolean shouldShowName(StandInAbnormalityEntity entity, double distanceSquared) {
		return distanceSquared <= 64;
	}

	@Override
	@SuppressWarnings("unchecked")
	public void extractRenderState(StandInAbnormalityEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.delegate = null;
		state.visual = null;
		var id = entity.appearanceKey();
		var appearance = appearances.get(entity);
		if (appearance == null || !appearance.id.equals(id)) {
			var profile = StandInAppearanceProfiles.get(StandInAppearance.fromPublicKey(id));
			var proxy = profile.proxyType().create(entity.level(), EntitySpawnReason.LOAD);
			if (proxy == null) {
				return;
			}
			appearance = new Appearance(id, proxy, profile.scale());
			appearances.put(entity, appearance);
		}
		var proxy = appearance.proxy;
		if (proxy.level() != entity.level()) {
			appearances.remove(entity);
			return;
		}
		proxy.absSnapTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(partialTick), entity.getXRot(partialTick));
		state.delegate = (EntityRenderer<Entity, EntityRenderState>) entityRenderDispatcher.getRenderer(proxy);
		state.visual = state.delegate.createRenderState(proxy, partialTick);
		state.visual.nameTag = null;
		state.scale = appearance.scale;
	}

	private static final class Appearance {
		private final Identifier id;
		private final Entity proxy;
		private final float scale;

		private Appearance(Identifier id, Entity proxy, float scale) {
			this.id = id;
			this.proxy = proxy;
			this.scale = scale;
		}
	}

	@Override
	public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poses, collector, camera);
		if (state.delegate != null) {
			poses.pushPose();
			try {
				poses.scale(state.scale, state.scale, state.scale);
				state.delegate.submit(state.visual, poses, collector, camera);
			} finally {
				poses.popPose();
			}
		}
	}

	public static final class State extends EntityRenderState {
		private EntityRenderer<Entity, EntityRenderState> delegate;
		private EntityRenderState visual;
		private float scale;
	}
}
