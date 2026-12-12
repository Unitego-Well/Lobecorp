package org.unitego.lobecorp.client.visual.camera;

import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.visual.camera.CameraControl.Frame;

@SuppressWarnings("RedundantModifier")
public interface ICameraController {
	default @Nullable Frame independent(float partial) {
		return null;
	}

	/// 演出机位可隐藏常规 HUD、第一人称渲染及机位主体。
	default boolean hidesGameplay() {
		return false;
	}

	default Vec3 position(Vec3 normal, float partial) {
		return normal;
	}

	default void angles(ViewportEvent.ComputeCameraAngles event) {
	}

	default void fov(ViewportEvent.ComputeFov event) {
	}
}
