package org.unitego.lobecorp.registry.client.virtualentity;

import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.virtualentity.VirtualEntityRenderer;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.IdentityHashMap;
import java.util.Map;

public class VirtualEntityRenderers {
	private static final Map<VirtualEntityType<?>, VirtualEntityRenderer<?>> RENDERERS = new IdentityHashMap<>();
	public static final VirtualEntityRenderer<VirtualEntity> DEFAULT = (entity, partialTick) -> {
		if (entity.animation() == null || entity.texture() == null) {
			return (_, _, _, _) -> {
			};
		}
		return LcAnimationDisplays.modelFrame(entity.animation(), entity.texture(), entity.level(), partialTick);
	};

	public static <T extends VirtualEntity> void register(VirtualEntityType<T> type, VirtualEntityRenderer<T> renderer) {
		if (RENDERERS.putIfAbsent(type, renderer) != null) {
			throw new IllegalStateException("Duplicate virtual entity renderer");
		}
	}

	public static VirtualEntityRenderer<?> renderer(VirtualEntityType<?> type) {
		return RENDERERS.getOrDefault(type, DEFAULT);
	}

	@SuppressWarnings("unchecked")
	public static <T extends VirtualEntity> VirtualEntityRenderer<T> renderer(T entity) {
		return (VirtualEntityRenderer<T>) RENDERERS.getOrDefault(entity.type(), DEFAULT);
	}

	public static boolean isRegistered(VirtualEntityType<?> type) {
		return RENDERERS.containsKey(type);
	}
}
