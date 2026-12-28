package org.unitego.lobecorp.client.particle.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.config.ConductorRules;
import org.unitego.lobecorp.events.client.ClientRuntimeEvents;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.registry.particle.LcParticleTypes;
import org.unitego.lobecorp.registry.sound.SweeperSoundEvents;
import org.unitego.lobecorp.registry.sound.VioletOrdealSoundEvents;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponShotEffect;
import org.unitego.lobecorp.world.item.component.weapon.HitscanShotComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;

import java.util.HashMap;
import java.util.Map;

public final class CombatPresentation {
	private static final int SHOT_PRESENTATION_RETENTION_TICKS = 40;
	private static final Map<Long, ShotTrailState> SHOT_TRAILS = new HashMap<>();

	private CombatPresentation() {
	}

	public static void tick(ClientLevel level) {
		long now = level.getGameTime();
		SHOT_TRAILS.values().removeIf(state -> state.expires() <= now);
		for (var entity : VirtualEntities.data(level).mirrors().values()) {
			if (entity.isRemoved() || entity.isExpired() || !entity.host().isAvailable(entity)) {
				continue;
			}
			if (entity instanceof WeaponShotEffect) {
				var trail = SHOT_TRAILS.get(entity.id());
				if ((trail == null || !trail.terminal()) && nearCamera(entity.position())
						&& Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
					particle(level, ParticleTypes.END_ROD, entity.position(), Vec3.ZERO);
					SHOT_TRAILS.put(entity.id(), new ShotTrailState(now + SHOT_PRESENTATION_RETENTION_TICKS, false));
				}
			} else if (entity instanceof ParadiseSpikeEffect) {
				burst(level, ParticleTypes.END_ROD, entity.position().add(0, .1, 0), 4, .7, .05, .01);
			}
		}
	}

	public static void clearShotHistory() {
		SHOT_TRAILS.clear();
	}

	static boolean needsTerminalShot(Map<Long, ShotTrailState> trails, long id, long now) {
		var previous = trails.put(id, new ShotTrailState(now + SHOT_PRESENTATION_RETENTION_TICKS, true));
		return previous == null || previous.expires() <= now;
	}

	public static void play(ClientLevel level, CombatPresentationPayload cue) {
		var position = cue.position();
		int subject = (int) cue.subject();
		switch (cue.kind()) {
			case REMOTE_SHOT_START -> particle(level, ParticleTypes.END_ROD, position, Vec3.ZERO);
			case SHOT_END -> {
				if (needsTerminalShot(SHOT_TRAILS, cue.subject(), level.getGameTime())) {
					int samples = (int) Math.clamp(Math.ceil(cue.extent().length()), 1, 32);
					for (int index = 1; index <= samples; index++) {
						particle(level, ParticleTypes.END_ROD, position.add(cue.extent().scale((double) index / samples)), Vec3.ZERO);
					}
				}
			}
			case PARADISE_STRIKE -> burst(level, ParticleTypes.END_ROD, position.add(0, 1.25, 0), 32, .7, 1.2, .05);
			case SOLEMN_IMPACT -> {
				if (IEgoWeapon.provider(Item.byId(subject)) instanceof IEgoWeapon weapon
						&& weapon.attackDefinition() instanceof RangedAttackDefinition ranged
						&& ranged.shot() instanceof HitscanShotComponent shot) {
					shot.impactParticle().ifPresent(particle -> burst(level, particle.get(), position,
							3 + level.getRandom().nextInt(2), .15, .15, 0));
				}
			}
			case WARDEN_CHARGE -> sound(level, position, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE,
					ConductorRules.WARDEN_SONIC_VOLUME, ConductorRules.WARDEN_SONIC_PITCH);
			case WARDEN_FIRE -> {
				var direction = cue.extent().normalize();
				var density = Minecraft.getInstance().options.particles().get();
				for (int step = 1; step < CombatPresentationPayload.sonicSteps(cue.extent()); step++) {
					var sample = position.add(direction.scale(step));
					if (nearCamera(sample) && density != ParticleStatus.MINIMAL
							&& (density != ParticleStatus.DECREASED || level.getRandom().nextInt(3) != 0)) {
						particle(level, ParticleTypes.SONIC_BOOM, sample, Vec3.ZERO);
					}
				}
				if (cue.audible()) {
					sound(level, position, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE,
							ConductorRules.WARDEN_SONIC_VOLUME, ConductorRules.WARDEN_SONIC_PITCH);
				}
			}
			case BREEZE_CHARGE -> sound(level, position, SoundEvents.BREEZE_INHALE, SoundSource.HOSTILE, 1, 1);
			case BREEZE_FIRE -> sound(level, position, SoundEvents.BREEZE_SHOOT, SoundSource.HOSTILE,
					ConductorRules.BREEZE_SHOOT_VOLUME, 1);
			case SWEEPER_STRIKE -> particle(level, switch (subject) {
				case 1 -> LcParticleTypes.SIMPLE_LONG_SLASH.get();
				case 2 -> LcParticleTypes.SIMPLE_DOUBLE_SLASH.get();
				default -> LcParticleTypes.SIMPLE_SHORT_SLASH.get();
			}, position, Vec3.ZERO);
			case SWEEPER_SWEEP_BLOOD -> sweep(level, position, cue.extent(), LcParticleTypes.BLOOD.get());
			case SWEEPER_SWEEP_ITEM -> sweep(level, position, cue.extent(),
					new ItemParticleOption(ParticleTypes.ITEM, Item.byId(subject)));
			case SWEEPER_STEP -> sound(level, position, SweeperSoundEvents.SWEEPER_MOVE.get(), SoundSource.HOSTILE, .65F, 1);
			case SWEEPER_TAKEOFF -> {
				if (nearCamera(position)) {
					leap(level, position, subject, false);
				}
				if (cue.audible()) {
					sound(level, position, SweeperSoundEvents.SWEEPER_JUMP.get(), SoundSource.HOSTILE, .8F, 1);
				}
			}
			case SWEEPER_LAND -> {
				if (nearCamera(position)) {
					leap(level, position, subject, true);
				}
				if (cue.audible()) {
					ClientRuntimeEvents.onSweeperLanding(level, position);
					sound(level, position, SweeperSoundEvents.SWEEPER_LAND.get(), SoundSource.HOSTILE, 1, 1);
				}
			}
			case WORK_CUE -> {
				var types = WorkType.values();
				if (subject >= 0 && subject < types.length) {
					workCue(level, position, cue.extent(), types[subject]);
				}
			}
			case RANGED_FIRE -> {
				if (IEgoWeapon.provider(Item.byId(subject)) instanceof IEgoWeapon weapon && weapon.attackDefinition() instanceof RangedAttackDefinition ranged) {
					sound(level, position, ranged.sound().get(), SoundSource.PLAYERS, .6F, 1);
				}
			}
			case FRUIT_STEP -> sound(level, position, VioletOrdealSoundEvents.FRUIT_WALK.get(), SoundSource.HOSTILE, .5F, 1);
			case FRUIT_BURST -> sound(level, position, VioletOrdealSoundEvents.FRUIT_SUICIDE.get(), SoundSource.HOSTILE, 2, 1);
			case FRUIT_DEATH -> sound(level, position, VioletOrdealSoundEvents.FRUIT_DEATH.get(), SoundSource.HOSTILE, 1, 1);
		}
	}

	private static boolean nearCamera(Vec3 position) {
		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		return camera.isInitialized() && CombatPresentationPayload.withinParticleRange(camera.position(), position);
	}

	private static void workCue(ClientLevel level, Vec3 position, Vec3 soundOffset, WorkType type) {
		var particle = switch (type) {
			case INSTINCT -> ParticleTypes.CRIT;
			case INSIGHT -> ParticleTypes.END_ROD;
			case ATTACHMENT -> ParticleTypes.NOTE;
			case REPRESSION -> ParticleTypes.ELECTRIC_SPARK;
		};
		burst(level, particle, position, 8, .2, .2, .02);
		if (type == WorkType.ATTACHMENT) {
			sound(level, position.add(soundOffset), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, .7F, 1);
		}
	}

	private static void leap(ClientLevel level, Vec3 position, int blockState, boolean landing) {
		var center = position.add(0, .1, 0);
		double horizontal = landing ? 1.5 : .6;
		double vertical = landing ? .2 : .1;
		double smokeSpeed = landing ? .05 : .04;
		burst(level, ParticleTypes.POOF, center, landing ? 40 : 12, horizontal, vertical, smokeSpeed);
		burst(level, LcParticleTypes.SHORT_SMOKE.get(), center, landing ? 24 : 12, horizontal, vertical, smokeSpeed);
		burst(level, ParticleTypes.ASH, center, landing ? 16 : 8, horizontal, vertical, landing ? .02 : .04);
		var block = Block.stateById(blockState);
		if (!block.isAir()) {
			burst(level, new BlockParticleOption(ParticleTypes.BLOCK, block), center, landing ? 30 : 12,
					horizontal, vertical, landing ? .1 : .04);
		}
	}

	private static void sweep(ClientLevel level, Vec3 position, Vec3 size, ParticleOptions options) {
		var random = level.getRandom();
		for (int index = 0; index < 4; index++) {
			var point = position.add(random.nextDouble() * size.x, random.nextDouble() * size.y, random.nextDouble() * size.z);
			particle(level, options, point, new Vec3((random.nextDouble() - .5) * .16,
					.08 + random.nextDouble() * .12, (random.nextDouble() - .5) * .16));
		}
	}

	private static void burst(ClientLevel level, ParticleOptions options, Vec3 position, int count,
	                         double horizontal, double vertical, double speed) {
		var random = level.getRandom();
		for (int index = 0; index < count; index++) {
			var point = position.add(random.nextGaussian() * horizontal, random.nextGaussian() * vertical,
					random.nextGaussian() * horizontal);
			particle(level, options, point, new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(speed));
		}
	}

	private static void particle(ClientLevel level, ParticleOptions options, Vec3 position, Vec3 velocity) {
		level.addParticle(options, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
	}

	private static void sound(ClientLevel level, Vec3 position, SoundEvent sound, SoundSource source, float volume, float pitch) {
		level.playLocalSound(position.x, position.y, position.z, sound, source, volume, pitch, false);
	}

	record ShotTrailState(long expires, boolean terminal) {
	}
}
