package org.unitego.lobecorp.client.particle.equipment;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class ButterflyParticle extends SingleQuadParticle {
	private final SpriteSet sprites;

	public ButterflyParticle(ClientLevel level, double x, double y, double z,
	                         double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites, RandomSource random) {
		super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites.first());
		this.sprites = sprites;
		this.xd = xSpeed;
		this.yd = ySpeed;
		this.zd = zSpeed;
		this.lifetime = 8 + random.nextInt(4);
		this.quadSize = 0.15F + random.nextFloat() * 0.1F;
		this.setSize(quadSize, quadSize);
		this.setSpriteFromAge(sprites);
	}

	@Override
	protected Layer getLayer() {
		return Layer.OPAQUE;
	}

	@Override
	public float getQuadSize(float partialTick) {
		float progress = (age + partialTick) / lifetime;
		return quadSize * (1.0F - progress * progress * 0.5F);
	}

	@Override
	public void tick() {
		super.tick();
		if (isAlive()) {
			setSpriteFromAge(sprites);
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
			return new ButterflyParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites, random);
		}
	}
}
