package org.unitego.lobecorp.registry.client.entity;

import com.google.common.reflect.TypeToken;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.unitego.lobecorp.client.render.pit.PitRendering;
import org.unitego.lobecorp.client.entity.renderer.EntityCorpseRenderer;
import org.unitego.lobecorp.event.EntityCorpseReverseEvent;
import org.unitego.lobecorp.world.entity.EntityCorpse;

public interface RegisterRenderStateModifiers {
	public static void onRegister(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {
		}, PitRendering::extractEntity);
		event.registerEntityModifier(new TypeToken<EntityCorpseRenderer<EntityCorpse<?>>>(EntityCorpseRenderer.class) {
		}, (entity, renderState) -> {
			Entity ownerEntity = entity.getOwnerEntity();

			if (ownerEntity == null) {
				return;
			}

			if (EntityCorpseReverseEvent.contains(ownerEntity.getType())) {
				renderState.setRenderData(EntityCorpseRenderer.IS_REVERSE, false);
			}
		});
	}
}
