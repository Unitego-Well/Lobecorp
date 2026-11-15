package org.unitego.lobecorp.registry.client.virtualentity;

import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.virtualentity.VirtualEntityRenderer;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.IdentityHashMap;
import java.util.Map;

public interface VirtualEntityRenderers {
	Map<VirtualEntityType<?>, VirtualEntityRenderer<?>> RENDERERS = new IdentityHashMap<>();

	static <T extends VirtualEntity> void register(VirtualEntityType<T> type, VirtualEntityRenderer<T> renderer) {
		if (RENDERERS.putIfAbsent(type, renderer) != null) {
			throw new IllegalStateException("Duplicate virtual entity renderer");
		}
	}

	static VirtualEntityRenderer<?> renderer(VirtualEntityType<?> type) {
		return RENDERERS.getOrDefault(type, DEFAULT);
	}

	@SuppressWarnings("unchecked")
	static <T extends VirtualEntity> VirtualEntityRenderer<T> renderer(T entity) {
		return (VirtualEntityRenderer<T>) RENDERERS.getOrDefault(entity.type(), DEFAULT);
	}

	VirtualEntityRenderer<VirtualEntity> DEFAULT = (entity, partialTick) -> {
		if (entity.animation() == null || entity.texture() == null) {
			return (_, _, _, _) -> {
			};
		}
		return LcAnimationDisplays.modelFrame(entity.animation(), entity.texture(), entity.level(), partialTick);
	};
}
