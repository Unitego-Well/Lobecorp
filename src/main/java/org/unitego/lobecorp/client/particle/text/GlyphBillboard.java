package org.unitego.lobecorp.client.particle.text;

import org.joml.Matrix4f;
import org.joml.Vector3f;

final class GlyphBillboard {
	private GlyphBillboard() {}

	static Matrix4f baseline(float x, float y, float z, float slope, float unit, float fallbackYaw) {
		return new Matrix4f().translation(x, y, z).rotateY(yaw(x, z, fallbackYaw)).rotateZ(slope).scale(unit, -unit, unit);
	}

	static Matrix4f face(Matrix4f baseline, float x, float y, float unit, float fallbackYaw) {
		var center = baseline.transformPosition(x, y, 0, new Vector3f());
		float pitch = (float) Math.atan2(center.y, Math.hypot(center.x, center.z));
		return new Matrix4f().translation(center).rotateY(yaw(center.x, center.z, fallbackYaw)).rotateX(pitch).scale(unit, -unit, unit);
	}

	private static float yaw(float x, float z, float fallback) {
		return x * x + z * z < 1.0e-10F ? fallback : (float) Math.atan2(-x, -z);
	}

	static float opacity(double age, int ticks) {
		if (ticks == 0) return 1;
		float progress = (float) Math.clamp(age / ticks, 0, 1);
		return progress * progress * (3 - 2 * progress);
	}
}
