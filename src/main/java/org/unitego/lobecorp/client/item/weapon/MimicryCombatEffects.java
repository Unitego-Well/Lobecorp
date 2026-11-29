package org.unitego.lobecorp.client.item.weapon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.network.tc.weapon.MimicryEffectPayload;

import java.util.ArrayList;
import java.util.List;

/// 拟态 084 战斗特效：切向飞射的血墨飞针与淡红速度线、蓄力聚能与蓄满强闪、音效与镜头冲击震动，以及实体前景置顶的 084 斩击爆发星芒。
public class MimicryCombatEffects {
	private static final int MAX_BURSTS = 48;
	private static final int MAX_NEEDLES = 220;
	private static final List<Burst> BURSTS = new ArrayList<>();
	private static final List<Burst> WORLD_BURSTS = new ArrayList<>();
	private static final List<Needle> NEEDLES = new ArrayList<>();
	private static long lastChargeTick = Long.MIN_VALUE;
	private static double shakeStartSeconds = Double.NEGATIVE_INFINITY;
	private static double shakeDurationSeconds;
	private static float shakePower;

	public static void trigger(ClientLevel level, MimicryEffectPayload.Kind kind, Vec3 position, Vec3 direction) {
		double now = MimicryWeaponTrail.renderClockSeconds(level);
		var random = level.getRandom();
		var dir = direction.lengthSqr() > 1.0e-6 ? direction.normalize() : new Vec3(0.0, 0.0, 1.0);

		switch (kind) {
			case HIT -> {
				float baseRoll = random.nextFloat() * Mth.TWO_PI;
				addBurst(new Burst(position, 0.28, 1.38F, baseRoll, 1.0F, 0.90F, 0.88F, now));
				addBurst(new Burst(position, 0.22, 0.95F, baseRoll + 0.785F, 1.0F, 0.68F, 0.66F, now));
				spawnNeedleSpray(position, dir, 14, 0.22, 0.46, 0.64F, 0.11F, 0.34, now, random);
				MimicryWeaponTrail.spawnSparkBurst(level, position, dir, 10, 0.18);
				triggerCameraShake(0.70F, 0.15, position, now);
				playHitSound(level, position, false);
			}
			case HEAVY_HIT -> {
				float baseRoll = random.nextFloat() * Mth.TWO_PI;
				addBurst(new Burst(position, 0.42, 2.25F, baseRoll, 1.0F, 0.96F, 0.92F, now));
				addBurst(new Burst(position, 0.34, 1.65F, baseRoll + 0.785F, 1.0F, 0.74F, 0.70F, now));
				spawnNeedleSpray(position, dir, 22, 0.28, 0.60, 0.85F, 0.13F, 0.42, now, random);
				MimicryWeaponTrail.spawnSparkBurst(level, position, dir, 18, 0.24);
				MimicryWeaponTrail.spawnAccentEye(position, 0.62F, false);
				triggerCameraShake(1.65F, 0.28, position, now);
				playHitSound(level, position, true);
			}
			case CHARGE_READY -> {
				var anchor = MimicryWeaponTrail.recentChargeAnchor(0.25);
				var spawnPos = anchor != null ? anchor : position;
				addBurst(WORLD_BURSTS, new Burst(spawnPos, 0.42, 2.15F, 0.0F, 1.0F, 0.98F, 0.92F, now));
				addBurst(WORLD_BURSTS, new Burst(spawnPos, 0.34, 1.48F, 0.785F, 1.0F, 0.72F, 0.68F, now));
				spawnNeedleSpray(spawnPos, Vec3.ZERO, 18, 0.18, 0.36, 0.62F, 0.10F, 0.32, now, random);
				MimicryWeaponTrail.spawnSparkBurst(level, spawnPos, Vec3.ZERO, 16, 0.16);
				MimicryWeaponTrail.spawnAccentEye(spawnPos, 0.58F, false);
				triggerCameraShake(0.48F, 0.14, spawnPos, now);
				playChargeReadySound(level, spawnPos);
			}
			case GUARD_BLOCK -> {
				addBurst(WORLD_BURSTS, new Burst(position, 0.28, 1.28F, random.nextFloat() * Mth.TWO_PI, 1.0F, 0.88F, 0.84F, now));
				spawnNeedleSpray(position, dir.scale(-1.0), 12, 0.18, 0.36, 0.55F, 0.10F, 0.28, now, random);
				MimicryWeaponTrail.spawnSparkBurst(level, position, dir.scale(-1.0), 10, 0.16);
				triggerCameraShake(0.62F, 0.14, position, now);
				playGuardSound(level, position);
			}
			case PUSH -> {
				addBurst(WORLD_BURSTS, new Burst(position, 0.30, 1.32F, random.nextFloat() * Mth.TWO_PI, 1.0F, 0.84F, 0.82F, now));
				spawnNeedleSpray(position, dir, 12, 0.22, 0.42, 0.58F, 0.10F, 0.30, now, random);
				MimicryWeaponTrail.spawnSparkBurst(level, position, dir, 8, 0.18);
				triggerCameraShake(0.45F, 0.13, position, now);
				playPushSound(level, position);
			}
		}
	}

	public static void playSwingSound(ClientLevel level, Vec3 pos, boolean heavy) {
		var random = level.getRandom();
		float pitch = heavy ? (0.52F + random.nextFloat() * 0.08F) : (0.68F + random.nextFloat() * 0.12F);
		float vol = heavy ? 1.05F : 0.82F;
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, vol, pitch, false);
		if (heavy) {
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.72F, 0.56F, false);
		}
	}

	private static void playChargeReadySound(ClientLevel level, Vec3 pos) {
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.85F, 1.25F, false);
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.05F, 1.55F, false);
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.42F, 0.62F, false);
	}

	private static void playHitSound(ClientLevel level, Vec3 pos, boolean heavy) {
		var random = level.getRandom();
		float jitter = (random.nextFloat() - 0.5F) * 0.12F;
		if (heavy) {
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 0.88F, 0.76F + jitter, false);
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.10F, 0.68F + jitter, false);
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.36F, 0.62F + jitter, false);
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.75F, 0.58F + jitter, false);
		} else {
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.96F, 0.84F + jitter, false);
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.85F, 0.72F + jitter, false);
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.52F, 0.66F + jitter, false);
		}
	}

	private static void playGuardSound(ClientLevel level, Vec3 pos) {
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.00F, 0.88F, false);
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.45F, 1.48F, false);
	}

	private static void playPushSound(ClientLevel level, Vec3 pos) {
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.95F, 0.76F, false);
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 0.64F, false);
	}

	private static void triggerCameraShake(float power, double durationSeconds, Vec3 origin, double now) {
		var minecraft = Minecraft.getInstance();
		var camera = minecraft.gameRenderer.getMainCamera();
		if (!camera.isInitialized()) {
			return;
		}
		double dist = camera.position().distanceTo(origin);
		float atten = (float) Math.clamp(1.0 - dist / 10.0, 0.0, 1.0);
		float effective = power * atten;
		if (effective <= 0.02F) {
			return;
		}
		double elapsed = now - shakeStartSeconds;
		float current = (elapsed >= 0.0 && elapsed < shakeDurationSeconds)
				? shakePower * (float) (1.0 - elapsed / shakeDurationSeconds) : 0.0F;
		if (effective >= current) {
			shakePower = effective;
			shakeStartSeconds = now;
			shakeDurationSeconds = durationSeconds;
		}
	}

	public static void applyCameraShake(ViewportEvent.ComputeCameraAngles event) {
		var level = Minecraft.getInstance().level;
		if (level == null || shakeDurationSeconds <= 0.0) {
			return;
		}
		double now = (level.getGameTime() + event.getPartialTick()) / 20.0;
		double elapsed = now - shakeStartSeconds;
		if (elapsed < 0.0 || elapsed >= shakeDurationSeconds) {
			return;
		}
		float decay = (float) Math.pow(1.0 - elapsed / shakeDurationSeconds, 1.65);
		float amp = shakePower * decay;
		double t = elapsed * 58.0;
		event.setPitch(event.getPitch() + (float) Math.sin(t * 1.15) * 1.35F * amp);
		event.setYaw(event.getYaw() + (float) Math.cos(t * 0.92) * 0.95F * amp);
		event.setRoll(event.getRoll() + (float) Math.sin(t * 1.48) * 1.65F * amp);
	}

	public static void sampleChargeEnergy(ClientLevel level, Vec3 center) {
		long tick = level.getGameTime();
		if (tick == lastChargeTick) {
			return;
		}
		lastChargeTick = tick;

		var random = level.getRandom();
		double now = MimicryWeaponTrail.renderClockSeconds(level);
		var offset = new Vec3(
				(random.nextDouble() - 0.5) * 1.35,
				(random.nextDouble() - 0.5) * 1.15,
				(random.nextDouble() - 0.5) * 1.35
		);
		var start = center.add(offset);
		var vel = center.subtract(start).scale(0.18);
		addNeedle(new Needle(start, vel, 0.0, 0.44F, 0.065F, 0.24, 1.0F, 0.85F, 0.85F, now));
	}

	public static void spawnSlashNeedle(ClientLevel level, Vec3 origin, Vec3 tangent, float power, boolean speedLine) {
		var random = level.getRandom();
		double now = MimicryWeaponTrail.renderClockSeconds(level);
		var jitter = new Vec3(
				(random.nextDouble() - 0.5) * 0.22,
				(random.nextDouble() - 0.45) * 0.16,
				(random.nextDouble() - 0.5) * 0.22
		);
		var dir = tangent.add(jitter).normalize();
		double speed = (speedLine ? 0.34 : 0.22) + random.nextDouble() * 0.22 + power * 0.12;
		float halfLen = speedLine
				? (0.95F + random.nextFloat() * 0.55F + power * 0.30F)
				: (0.48F + random.nextFloat() * 0.38F + power * 0.22F);
		float halfWidth = speedLine
				? (0.022F + random.nextFloat() * 0.015F)
				: (0.085F + random.nextFloat() * 0.055F + power * 0.025F);
		double life = (speedLine ? 0.24 : 0.34) + random.nextDouble() * 0.14;
		float r = 1.0F;
		float g = speedLine ? 0.72F : 1.0F;
		float b = speedLine ? 0.76F : 1.0F;
		addNeedle(new Needle(origin, dir.scale(speed), speedLine ? 0.0 : 0.010, halfLen, halfWidth, life, r, g, b, now));
	}

	public static void tick() {
		var level = Minecraft.getInstance().level;
		if (level == null) {
			clear();
			return;
		}
		if (Minecraft.getInstance().isPaused()) {
			return;
		}

		double now = MimicryWeaponTrail.renderClockSeconds(level);
		BURSTS.removeIf(burst -> now - burst.bornSeconds >= burst.lifetimeSeconds);
		WORLD_BURSTS.removeIf(burst -> now - burst.bornSeconds >= burst.lifetimeSeconds);
		NEEDLES.removeIf(needle -> {
			if (now - needle.bornSeconds >= needle.lifetimeSeconds) {
				return true;
			}
			needle.step();
			return false;
		});
	}

	public static boolean hasForegroundBursts() {
		return !BURSTS.isEmpty();
	}

	public static boolean hasNeedles() {
		return !NEEDLES.isEmpty();
	}

	public static void emitForegroundBursts(VertexConsumer output, Vec3 cameraPos, double nowSeconds) {
		emitBursts(BURSTS, output, cameraPos, nowSeconds);
	}

	public static boolean hasWorldBursts() {
		return !WORLD_BURSTS.isEmpty();
	}

	public static void emitWorldBursts(VertexConsumer output, Vec3 cameraPos, double nowSeconds) {
		emitBursts(WORLD_BURSTS, output, cameraPos, nowSeconds);
	}

	private static void emitBursts(List<Burst> bursts, VertexConsumer output, Vec3 cameraPos, double nowSeconds) {
		if (bursts.isEmpty()) {
			return;
		}

		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		var camRot = new Quaternionf(camera.rotation());
		var camRight = new Vec3(camRot.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
		var camUp = new Vec3(camRot.transform(new Vector3f(0.0F, 1.0F, 0.0F)));

		for (var burst : bursts) {
			float age = (float) Math.clamp((nowSeconds - burst.bornSeconds) / burst.lifetimeSeconds, 0.0, 1.0);
			if (age >= 0.995F) {
				continue;
			}

			float grow = 1.0F - (1.0F - Math.min(1.0F, age * 3.2F)) * (1.0F - Math.min(1.0F, age * 3.2F));
			float half = burst.radius * Mth.lerp(grow, 0.35F, 1.08F);
			float alpha = (float) Math.pow(Math.max(1.0F - Math.max(0.0F, (age - 0.25F) / 0.75F), 0.0F), 1.4F);

			float cos = Mth.cos(burst.rollRad);
			float sin = Mth.sin(burst.rollRad);
			var right = camRight.scale(cos).add(camUp.scale(sin)).scale(half);
			var up = camUp.scale(cos).subtract(camRight.scale(sin)).scale(half);

			emitQuad(output, burst.position.subtract(cameraPos), right, up,
					burst.r, burst.g, burst.b, alpha);
		}
	}

	public static void emitNeedles(VertexConsumer output, Vec3 cameraPos, double nowSeconds) {
		if (NEEDLES.isEmpty()) {
			return;
		}

		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		var camRot = new Quaternionf(camera.rotation());
		var camRight = new Vec3(camRot.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
		var camUp = new Vec3(camRot.transform(new Vector3f(0.0F, 1.0F, 0.0F)));

		for (var needle : NEEDLES) {
			float age = (float) Math.clamp((nowSeconds - needle.bornSeconds) / needle.lifetimeSeconds, 0.0, 1.0);
			if (age >= 0.995F) {
				continue;
			}

			var center = needle.position.subtract(cameraPos);
			var vel = needle.velocity;
			Vec3 along;
			Vec3 across;
			if (vel.lengthSqr() > 1.0e-5) {
				along = vel.normalize();
				var toCam = center.lengthSqr() > 1.0e-5 ? center.scale(-1.0).normalize() : camUp;
				var cross = along.cross(toCam);
				across = cross.lengthSqr() > 1.0e-5 ? cross.normalize() : camRight;
			} else {
				along = camRight;
				across = camUp;
			}

			float shrink = Mth.lerp(age, 1.0F, 0.45F);
			float alpha = 1.0F - Mth.clamp((age - 0.45F) / 0.55F, 0.0F, 1.0F);
			emitQuad(output, center, along.scale(needle.halfLen * shrink), across.scale(needle.halfWidth * shrink),
					needle.r, needle.g, needle.b, alpha);
		}
	}

	public static void clear() {
		BURSTS.clear();
		WORLD_BURSTS.clear();
		NEEDLES.clear();
		lastChargeTick = Long.MIN_VALUE;
		shakeStartSeconds = Double.NEGATIVE_INFINITY;
		shakeDurationSeconds = 0.0;
		shakePower = 0.0F;
	}

	private static void spawnNeedleSpray(Vec3 origin, Vec3 biasDir, int count, double minSpeed, double maxSpeed,
	                                     float baseLen, float baseWidth, double baseLife, double now,
	                                     RandomSource random) {
		for (int i = 0; i < count; i++) {
			var spread = new Vec3(
					random.nextDouble() - 0.5,
					random.nextDouble() - 0.35,
					random.nextDouble() - 0.5
			);
			var dir = spread.lengthSqr() > 1.0e-5 ? spread.normalize() : new Vec3(0.0, 1.0, 0.0);
			if (biasDir.lengthSqr() > 1.0e-5) {
				dir = dir.scale(0.65).add(biasDir.scale(0.65)).normalize();
			}
			double speed = Mth.lerp(random.nextDouble(), minSpeed, maxSpeed);
			float len = baseLen * (0.70F + random.nextFloat() * 0.65F);
			float width = baseWidth * (0.72F + random.nextFloat() * 0.55F);
			double life = baseLife * (0.75 + random.nextDouble() * 0.50);
			addNeedle(new Needle(origin, dir.scale(speed), 0.016, len, width, life, 1.0F, 1.0F, 1.0F, now));
		}
	}

	private static void emitQuad(VertexConsumer output, Vec3 center, Vec3 right, Vec3 up,
	                             float r, float g, float b, float a) {
		var p0 = center.subtract(right).subtract(up);
		var p1 = center.add(right).subtract(up);
		var p2 = center.add(right).add(up);
		var p3 = center.subtract(right).add(up);

		output.addVertex((float) p0.x, (float) p0.y, (float) p0.z).setUv(0.0F, 0.0F).setColor(r, g, b, a);
		output.addVertex((float) p1.x, (float) p1.y, (float) p1.z).setUv(1.0F, 0.0F).setColor(r, g, b, a);
		output.addVertex((float) p2.x, (float) p2.y, (float) p2.z).setUv(1.0F, 1.0F).setColor(r, g, b, a);
		output.addVertex((float) p3.x, (float) p3.y, (float) p3.z).setUv(0.0F, 1.0F).setColor(r, g, b, a);
	}

	private static void addBurst(Burst burst) {
		addBurst(BURSTS, burst);
	}

	private static void addBurst(List<Burst> bursts, Burst burst) {
		if (bursts.size() >= MAX_BURSTS) {
			bursts.removeFirst();
		}
		bursts.add(burst);
	}

	private static void addNeedle(Needle needle) {
		if (NEEDLES.size() >= MAX_NEEDLES) {
			NEEDLES.removeFirst();
		}
		NEEDLES.add(needle);
	}

	private static class Burst {
		private final Vec3 position;
		private final double lifetimeSeconds;
		private final float radius;
		private final float rollRad;
		private final float r;
		private final float g;
		private final float b;
		private final double bornSeconds;

		private Burst(Vec3 position, double lifetimeSeconds, float radius, float rollRad,
		              float r, float g, float b, double bornSeconds) {
			this.position = position;
			this.lifetimeSeconds = lifetimeSeconds;
			this.radius = radius;
			this.rollRad = rollRad;
			this.r = r;
			this.g = g;
			this.b = b;
			this.bornSeconds = bornSeconds;
		}
	}

	private static class Needle {
		private Vec3 position;
		private Vec3 velocity;
		private final double gravity;
		private final float halfLen;
		private final float halfWidth;
		private final double lifetimeSeconds;
		private final float r;
		private final float g;
		private final float b;
		private final double bornSeconds;

		private Needle(Vec3 position, Vec3 velocity, double gravity, float halfLen, float halfWidth,
		               double lifetimeSeconds, float r, float g, float b, double bornSeconds) {
			this.position = position;
			this.velocity = velocity;
			this.gravity = gravity;
			this.halfLen = halfLen;
			this.halfWidth = halfWidth;
			this.lifetimeSeconds = lifetimeSeconds;
			this.r = r;
			this.g = g;
			this.b = b;
			this.bornSeconds = bornSeconds;
		}

		private void step() {
			position = position.add(velocity);
			velocity = new Vec3(velocity.x * 0.88, velocity.y * 0.88 - gravity, velocity.z * 0.88);
		}
	}
}
