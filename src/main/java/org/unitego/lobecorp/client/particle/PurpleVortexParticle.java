package org.unitego.lobecorp.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.registry.particle.VortexParticleTypes;

@NullMarked
public class PurpleVortexParticle extends SingleQuadParticle {
	private static final int FRAME_DURATION_TICKS = 2;
	private static final float QUAD_SIZE = 1.0F;
	private final SpriteSet sprites;

	public PurpleVortexParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.sprites = sprites;
		this.lifetime = VortexParticleTypes.FRAME_COUNT * FRAME_DURATION_TICKS;
		this.quadSize = QUAD_SIZE;
		this.gravity = 0.0F;
		this.hasPhysics = false;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	public int getLightCoords(float partialTick) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	public void tick() {
		if (this.age >= this.lifetime - 1) {
			this.remove();
			return;
		}

		super.tick();
		if (!this.removed) {
			this.setSprite(this.sprites.get(this.age / FRAME_DURATION_TICKS, VortexParticleTypes.FRAME_COUNT - 1));
		}
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType options, ClientLevel level,
		                               double x, double y, double z,
		                               double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			var particle = new PurpleVortexParticle(level, x, y, z, this.sprites);
			particle.setParticleSpeed(xSpeed, ySpeed, zSpeed);
			return particle;
		}
	}
}
