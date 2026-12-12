package org.unitego.lobecorp.client.photon.playback.timeline;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/// 客户端发射器不向服务器同步，停止不清除已有粒子。
public final class PhotonParticleStormBackend implements PhotonParticleStormTrack.Backend {
	private final Level level;
	private final Supplier<Vec3> position;
	private final @Nullable Entity attachment;

	public PhotonParticleStormBackend(Level level, Supplier<Vec3> position, @Nullable Entity attachment) {
		this.level = level;
		this.position = position;
		this.attachment = attachment;
	}

	@Override
	public PhotonParticleStormTrack.Emitter start(Identifier preset) {
		var engine = MolangParticleEngine.INSTANCE;
		var id = engine.resolveParticleId(preset);
		if (id == null || !engine.id2Emitter().containsKey(id)) {
			return InertEmitter.INSTANCE;
		}
		var emitter = new OwnedEmitter(level, position.get(), id);
		if (attachment != null) {
			emitter.attachEntity(attachment);
		}
		engine.addEmitter(emitter);
		return emitter;
	}

	private enum InertEmitter implements PhotonParticleStormTrack.Emitter {
		INSTANCE;
		@Override public void stop() {}
		@Override public void release() {}
		@Override public boolean finished() { return true; }
	}

	private static final class OwnedEmitter extends ParticleEmitter implements PhotonParticleStormTrack.Emitter {
		private boolean stopped;

		private OwnedEmitter(Level level, Vec3 position, Identifier preset) {
			super(level, position, preset);
		}

		@Override
		public void tick() {
			if (!stopped) {
				super.tick();
			} else if (activeParticleCount == 0) {
				remove();
			}
		}

		@Override public void stop() { stopped = true; }

		@Override public boolean finished() { return isRemoved(); }

		@Override
		public void release() {
			var engine = MolangParticleEngine.INSTANCE;
			if (engine.getEmitter(id) == this) {
				engine.removeEmitter(this, false);
			}
		}
	}
}
