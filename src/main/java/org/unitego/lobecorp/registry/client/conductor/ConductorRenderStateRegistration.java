package org.unitego.lobecorp.registry.client.conductor;

import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.unitego.lobecorp.client.conductor.render.ConductorRendering;

/// 指挥家实体渲染状态修饰器注册入口。
public interface ConductorRenderStateRegistration {
	public static void register(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {
		}, ConductorRendering::updateEntitySelection);
	}
}
