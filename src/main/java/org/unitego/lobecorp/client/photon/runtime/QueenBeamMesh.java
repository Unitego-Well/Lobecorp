package org.unitego.lobecorp.client.photon.runtime;

import com.google.gson.JsonObject;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.performance.PhotonSubmissionDiagnostics;

import javax.annotation.Nullable;

public final class QueenBeamMesh implements AutoCloseable {
	static final Identifier EFFECT = Lobecorp.id("the_queen_of_hatred/queen_laser_mesh");
	static final Mode MODE = Mode.valueOf(System.getProperty("lobecorp.photon.queenBeamMode", "LEGACY_2D"));
	private static long coldCastNanos;
	private static long warmCastNanos;
	private final PhotonGeoEffect effect;

	private QueenBeamMesh(PhotonGeoEffect effect) {
		this.effect = effect;
	}

	static @Nullable QueenBeamMesh create(Level level) {
		var definition = FXHelper.getCachedFX(EFFECT);
		if (definition == null) {
			return null;
		}
		var effect = new PhotonGeoEffect(definition, level);
		return new QueenBeamMesh(effect);
	}

	void update(Vec3 origin, Vec3 endpoint, float width, float opacity) {
		var direction = endpoint.subtract(origin);
		float length = (float) direction.length();
		if (length <= 0 || opacity <= 0) {
			effect.anchor(origin.toVector3f(), new Quaternionf(), new Vector3f(0.0001f));
			return;
		}
		var rotation = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), direction.scale(1 / length).toVector3f());
		float radius = width * opacity / 0.3192f;
		effect.anchor(origin.toVector3f(), rotation, new Vector3f(radius, radius, length / 12));
		effect.start();
		if (MODE == Mode.MESH_SINGLE) {
			if (effect.runtime().findObject("shell") instanceof ParticleEmitter shell) {
				shell.setSelfVisible(false);
			}
			if (effect.runtime().findObject("plasma") instanceof ParticleEmitter plasma) {
				plasma.setSelfVisible(false);
			}
		}
	}

	@Override
	public void close() {
		effect.close();
	}

	static void countCast(boolean warm, long duration) {
		if (warm) {
			warmCastNanos += duration;
		} else {
			coldCastNanos += duration;
		}
	}

	static Metrics snapshot() {
		return new Metrics(PhotonSubmissionDiagnostics.snapshot(), coldCastNanos, warmCastNanos);
	}

	static float opacity(float progress, boolean recovery) {
		float clamped = Math.clamp(progress, 0f, 1f);
		if (recovery) {
			float remaining = 1f - clamped;
			return remaining * remaining;
		}
		float inverse = 1f - clamped;
		return 1f - inverse * inverse * inverse;
	}

	enum Mode {
		EMPTY(0), LEGACY_2D(0), MESH_SINGLE(1), MESH_DUAL(2);

		final int layers;

		Mode(int layers) {
			this.layers = layers;
		}
	}

	public record Metrics(JsonObject nativeSubmissions, long coldCastNanos, long warmCastNanos) {}
}
