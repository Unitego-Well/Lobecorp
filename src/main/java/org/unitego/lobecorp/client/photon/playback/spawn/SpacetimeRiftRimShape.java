package org.unitego.lobecorp.client.photon.playback.spawn;

import com.lowdragmc.lowdraglib2.registry.annotation.LDLRegisterClient;
import com.lowdragmc.lowdraglib2.utils.Vector3fHelper;
import com.lowdragmc.photon.client.gameobject.emitter.IParticleEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.IShape;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.particle.TileParticle;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/// 从父发射器的水平裂缝粒子取当前颜色和尺寸，在真实裂岸上生成独立粒子。
@LDLRegisterClient(name = "lobecorp_spacetime_rift_rim", registry = "photon:shape")
public class SpacetimeRiftRimShape implements IShape {
	@Override
	public void nextPosVel(TileParticle particle, IParticleEmitter emitter, Vector3f position, Vector3f rotation, Vector3f scale) {
		var parent = emitter.transform().parent();
		if (parent != null && parent.sceneObject() instanceof ParticleEmitter surface) {
			for (var queue : surface.getParticles().values()) {
				for (var entry : queue) {
					if (entry instanceof TileParticle plane && !plane.isRemoved()) {
						emitFromBank(particle, plane, position, rotation, scale);
						return;
					}
				}
			}
		}
		particle.setRemoved(true);
	}

	private static void emitFromBank(TileParticle particle, TileParticle plane, Vector3f position, Vector3f rotation, Vector3f scale) {
		var state = plane.getRealColor(0);
		float phase = state.x;
		if (phase < 0.008f) {
			particle.setRemoved(true);
			return;
		}
		int seed = Math.round(state.y * 255) * 256 + Math.round(state.z * 255);
		var random = particle.getRandomSource();
		float halfLength = Mth.lerp(noise(seed, 3), 0.37f, 0.51f);
		float along = (random.nextFloat() * 2 - 1) * 0.96f * smoothStep(phase / 0.125f);
		float fraction = along * 0.5f + 0.5f;
		float spine = (brokenLine(seed, fraction * 5, 12) - 0.5f) * 0.17f
				+ (brokenLine(seed, fraction * 14, 28) - 0.5f) * 0.051f;
		float waist = Mth.lerp(noise(seed, 8), 0.38f, 0.64f);
		float envelope = Math.min(fraction / waist, (1 - fraction) / (1 - waist));
		float width = (float) Math.pow(envelope, 0.74) * Mth.lerp(noise(seed, 9), 0.15f, 0.27f);
		int side = random.nextBoolean() ? 1 : -1;
		float bank = side > 0 ? 0.52f + 0.81f * brokenLine(seed, fraction * 19, 90)
				: 0.58f + 0.75f * brokenLine(seed, fraction * 15, 64);
		float spread = smoothStep((phase - 0.085f * Math.abs(along) - 0.083f) / (0.40f - 0.083f));
		float seam = Mth.lerp(1 - Math.abs(along), 0.002f, 0.006f);
		float across = spine + side * (width * bank * spread + seam);

		// Horizontal 模式下 UV 的正方向分别是局部 +X、+Z；撤销着色器的平面旋转。
		float angle = noise(seed, 4) * Mth.TWO_PI;
		var size = plane.getRealSize(0);
		var offset = new Vector3f(along * halfLength, 0, across).rotateY(angle)
				.mul(size.x / 1.16f, 1, size.y / 1.16f).mul(scale);
		particle.setSimPos(Vector3fHelper.rotateYXY(offset, rotation).add(position).add(particle.getSimPosWithoutNoise()), true);
		var velocity = new Vector3f((random.nextFloat() - 0.5f) * 0.65f, 0.45f + random.nextFloat() * 0.85f, side)
				.normalize().mul(0.05f).rotateY(angle);
		particle.setInternalVelocity(Vector3fHelper.rotateYXY(velocity, rotation));
	}

	/// 与 spacetime_rift.fsh 的 randomAt、brokenLine 共用整数散列及插值顺序。
	private static float noise(int seed, int key) {
		int bits = seed + key * 0x9e3779b9;
		bits = (bits ^ (bits >>> 16)) * 0x7feb352d;
		bits = (bits ^ (bits >>> 15)) * 0x846ca68b;
		return Integer.toUnsignedLong(bits ^ (bits >>> 16)) * 0x1.0p-32f;
	}

	private static float brokenLine(int seed, float coordinate, int key) {
		int index = Mth.floor(coordinate);
		return Mth.lerp(coordinate - index, noise(seed, key + index), noise(seed, key + index + 1));
	}

	private static float smoothStep(float value) {
		float t = Mth.clamp(value, 0, 1);
		return t * t * (3 - 2 * t);
	}
}
