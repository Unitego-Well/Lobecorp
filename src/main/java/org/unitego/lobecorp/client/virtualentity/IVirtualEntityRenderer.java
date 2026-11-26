package org.unitego.lobecorp.client.virtualentity;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

public interface IVirtualEntityRenderer<T extends VirtualEntity> {
	ILcAnimationDisplay.Frame extract(T entity, float partialTick);

	default void onEvent(Level level, long runtimeId, Vec3 position, int event) {
	}
}
