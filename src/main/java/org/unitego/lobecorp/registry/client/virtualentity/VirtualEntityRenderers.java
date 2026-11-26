package org.unitego.lobecorp.registry.client.virtualentity;

import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.virtualentity.IVirtualEntityRenderer;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.IdentityHashMap;
import java.util.Map;

public class VirtualEntityRenderers {
	private static final Map<VirtualEntityType<?>, IVirtualEntityRenderer<?>> RENDERERS = new IdentityHashMap<>();
	public static final IVirtualEntityRenderer<VirtualEntity> DEFAULT = (entity, partialTick) -> {
		if (entity.animation() == null || entity.texture() == null) {
			return (_, _, _, _) -> {
			};
		}
		return LcAnimationDisplays.modelFrame(entity.animation(), entity.texture(), entity.level(), partialTick);
	};

	public static <T extends VirtualEntity> void register(VirtualEntityType<T> type, IVirtualEntityRenderer<T> renderer) {
		if (RENDERERS.putIfAbsent(type, renderer) != null) {
			throw new IllegalStateException("Duplicate virtual entity renderer");
		}
	}

	public static IVirtualEntityRenderer<?> renderer(VirtualEntityType<?> type) {
		return RENDERERS.getOrDefault(type, DEFAULT);
	}

	@SuppressWarnings("unchecked")
	public static <T extends VirtualEntity> IVirtualEntityRenderer<T> renderer(T entity) {
		return (IVirtualEntityRenderer<T>) RENDERERS.getOrDefault(entity.type(), DEFAULT);
	}

	public static boolean isRegistered(VirtualEntityType<?> type) {
		return RENDERERS.containsKey(type);
	}
}
