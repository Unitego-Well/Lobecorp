package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.FXObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan;
import org.unitego.lobecorp.client.photon.playback.PhotonEffectPlayback;
import org.unitego.lobecorp.client.photon.playback.PhotonNamedAccess;
import org.unitego.lobecorp.event.EntitySkillEvent;
import org.unitego.lobecorp.network.tc.QueenSkillEffectPayload;
import org.unitego.lobecorp.registry.world.entity.skill.TheQueenOfHatredSkills;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.virtualentity.MagicStarVirtualEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/// 憎恶皇后技能与虚拟实体星弹的 Photon 原生特效管理器。
/// 所有绑定实体的实例均通过 FXObject.setOnUpdateFrame 按渲染帧 partialTick 插值更新锚点，保证跟随移动平滑。
public class QueenSkillEffects {
	private static final Identifier FX_ARCANA_CAST = Lobecorp.id("the_queen_of_hatred/queen_arcana_cast");
	private static final Identifier FX_STAR_SLASH = Lobecorp.id("the_queen_of_hatred/queen_star_slash");
	private static final Identifier FX_ASTRAL_STEP = Lobecorp.id("the_queen_of_hatred/queen_astral_step");
	private static final Identifier FX_REPEL_NOVA = Lobecorp.id("the_queen_of_hatred/queen_repel_nova");
	private static final Identifier FX_CONVERGENT = Lobecorp.id("the_queen_of_hatred/queen_convergent_collapse");
	private static final Identifier FX_PILLAR = Lobecorp.id("the_queen_of_hatred/queen_retribution_pillar");
	private static final Identifier FX_STARFALL = Lobecorp.id("the_queen_of_hatred/queen_starfall_canopy");
	private static final Identifier FX_HELIX = Lobecorp.id("the_queen_of_hatred/queen_helix_cataclysm");
	private static final Identifier FX_PHASE_CORROSION = Lobecorp.id("the_queen_of_hatred/queen_phase_corrosion");
	private static final Identifier FX_RAVENOUS_BITE = Lobecorp.id("the_queen_of_hatred/queen_ravenous_bite");
	private static final Identifier FX_TAIL_WHIP = Lobecorp.id("the_queen_of_hatred/queen_serpent_tail_whip");
	private static final Identifier FX_RAMPAGE_CHARGE = Lobecorp.id("the_queen_of_hatred/queen_rampage_charge");
	private static final Identifier FX_CATACLYSM_BEAM = Lobecorp.id("the_queen_of_hatred/queen_cataclysm_beam");
	private static final Identifier FX_HATRED_RUPTURE = Lobecorp.id("the_queen_of_hatred/queen_hatred_rupture");
	private static final Identifier FX_MAGIC_STAR = Lobecorp.id("the_queen_of_hatred/queen_magic_star");

	private static final List<Identifier> ALL_FX = List.of(
			FX_ARCANA_CAST, FX_STAR_SLASH, FX_ASTRAL_STEP, FX_REPEL_NOVA, FX_CONVERGENT,
			FX_PILLAR, FX_STARFALL, FX_HELIX, FX_PHASE_CORROSION, FX_RAVENOUS_BITE,
			FX_TAIL_WHIP, FX_RAMPAGE_CHARGE, FX_CATACLYSM_BEAM, FX_HATRED_RUPTURE, FX_MAGIC_STAR
	);

	private static final Map<Long, ActiveEffect> BOUND = new HashMap<>();
	private static final List<ActiveEffect> WORLD = new ArrayList<>();
	private static final Map<Long, StarEffect> STARS = new HashMap<>();
	private static final double SHAKE_RANGE = 40.0;

	private static long shakeStartTick = Long.MIN_VALUE;
	private static int shakeDurationTicks;
	private static float shakePower;

	public static void registerPreload() {
		FXHelper.keepPreloaded(ALL_FX);
	}

	public static void onSkillStarted(EntitySkillEvent.Started event) {
		if (!(event.getEntity() instanceof TheQueenOfHatred queen)
				|| !(queen.level() instanceof ClientLevel level)) {
			return;
		}
		var runtime = event.getRuntime();
		var skillId = runtime.skill().id();

		if (skillId.equals(TheQueenOfHatredSkills.MARK.getId())
				|| skillId.equals(TheQueenOfHatredSkills.DAMAGE_REDUCTION.getId())
				|| skillId.equals(TheQueenOfHatredSkills.PURIFICATION.getId())
				|| skillId.equals(TheQueenOfHatredSkills.SLOWNESS.getId())
				|| skillId.equals(TheQueenOfHatredSkills.REFRACTION.getId())
				|| skillId.equals(TheQueenOfHatredSkills.PILLAR_OF_LIGHT.getId())
				|| skillId.equals(TheQueenOfHatredSkills.STARFALL.getId())) {
			spawnBound(level, runtime.id(), FX_ARCANA_CAST, queen, 1.2F, 1.15F, true,
					queen.isPhaseTwo() ? 1.15F : 1.0F);
		} else if (skillId.equals(TheQueenOfHatredSkills.CATACLYSM_BEAM.getId())) {
			spawnBound(level, runtime.id(), FX_CATACLYSM_BEAM, queen, 0.0F, 1.25F, true, 1.0F);
		}
	}

	public static void onSkillActivated(EntitySkillEvent.Activated event) {
		if (!(event.getEntity() instanceof TheQueenOfHatred queen)
				|| !(queen.level() instanceof ClientLevel level)) {
			return;
		}
		var runtime = event.getRuntime();
		var skillId = runtime.skill().id();

		if (skillId.equals(TheQueenOfHatredSkills.ATTACK.getId())) {
			float scale = runtime.sequenceStage() == 0 ? 0.92F : 1.08F;
			spawnWorld(level, FX_STAR_SLASH, queen, 0.0F, 1.1F, false, scale);
		} else if (skillId.equals(TheQueenOfHatredSkills.SWEEP.getId())) {
			spawnWorld(level, FX_STAR_SLASH, queen, 0.0F, 1.1F, false, queen.isPhaseTwo() ? 1.35F : 1.18F);
		} else if (skillId.equals(TheQueenOfHatredSkills.SPIN.getId())) {
			spawnWorld(level, FX_STAR_SLASH, queen, 0.0F, 1.05F, false, 1.45F);
			spawnWorldAt(level, FX_REPEL_NOVA, queen.position().add(0.0, 0.15, 0.0), queen.getYRot(), 0.55F);
		} else if (skillId.equals(TheQueenOfHatredSkills.BLINK.getId())
				|| skillId.equals(TheQueenOfHatredSkills.DASH.getId())) {
			spawnWorldAt(level, FX_ASTRAL_STEP, queen.getBoundingBox().getCenter(), queen.getYRot(), 1.0F);
		} else if (skillId.equals(TheQueenOfHatredSkills.CONVERGENT.getId())) {
			spawnBound(level, runtime.id(), FX_CONVERGENT, queen, 0.0F, 0.15F, false, 1.0F);
		} else if (skillId.equals(TheQueenOfHatredSkills.HELIX_BEAM.getId())) {
			spawnBound(level, runtime.id(), FX_HELIX, queen, 0.0F, 1.55F, false, 1.0F);
			triggerCameraShake(level, queen.position(), 1.45F, 16);
		} else if (skillId.equals(TheQueenOfHatredSkills.MONSTER_BITE.getId())) {
			spawnWorld(level, FX_RAVENOUS_BITE, queen, 0.0F, 1.15F, false, 1.05F);
			triggerCameraShake(level, queen.position(), 0.55F, 7);
		} else if (skillId.equals(TheQueenOfHatredSkills.HATRED_CHARGE.getId())) {
			spawnBound(level, runtime.id(), FX_RAMPAGE_CHARGE, queen, 0.0F, 1.15F, false, 1.05F);
			triggerCameraShake(level, queen.position(), 0.72F, 10);
		} else if (skillId.equals(TheQueenOfHatredSkills.CATACLYSM_BEAM.getId())) {
			triggerCameraShake(level, queen.position(), 1.25F, 18);
		}
	}

	public static void onSkillEnded(EntitySkillEvent event) {
		if (!(event.getEntity() instanceof TheQueenOfHatred queen) || !queen.level().isClientSide()) {
			return;
		}
		var bound = BOUND.remove(event.getRuntime().id());
		retireBound(bound);
	}

	public static void triggerWorldEffect(ClientLevel level, QueenSkillEffectPayload.Kind kind,
	                                      Vec3 position, float yawDegrees, float scale) {
		switch (kind) {
			case ARCANA_CAST -> spawnWorldAt(level, FX_ARCANA_CAST, position, yawDegrees, scale);
			case ASTRAL_STEP -> spawnWorldAt(level, FX_ASTRAL_STEP, position, yawDegrees, scale);
			case REPEL_NOVA -> {
				spawnWorldAt(level, FX_REPEL_NOVA, position, yawDegrees, scale);
				triggerCameraShake(level, position, 0.95F, 10);
			}
			case RETRIBUTION_PILLAR -> {
				spawnWorldAt(level, FX_PILLAR, position, yawDegrees, scale);
				triggerCameraShake(level, position, 1.15F, 11);
			}
			case STARFALL_CANOPY -> spawnWorldAt(level, FX_STARFALL, position, yawDegrees, scale);
			case PHASE_CORROSION -> {
				spawnWorldAt(level, FX_PHASE_CORROSION, position, yawDegrees, scale);
				triggerCameraShake(level, position, 1.85F, 22);
			}
			case HATRED_RUPTURE -> {
				spawnWorldAt(level, FX_HATRED_RUPTURE, position, yawDegrees, scale);
				triggerCameraShake(level, position, 0.48F, 6);
			}
			case SERPENT_TAIL_WHIP -> {
				spawnWorldAt(level, FX_TAIL_WHIP, position, yawDegrees, scale);
				triggerCameraShake(level, position, 1.20F, 12);
			}
			case CONVERGENT_BURST_SHAKE -> {
				spawnWorldAt(level, FX_REPEL_NOVA, position, yawDegrees, 0.85F);
				triggerCameraShake(level, position, 1.55F, 16);
			}
		}
	}

	public static void tick() {
		var level = Minecraft.getInstance().level;
		if (level == null) {
			clear();
			return;
		}
		var boundIt = BOUND.entrySet().iterator();
		while (boundIt.hasNext()) {
			var active = boundIt.next().getValue();
			if (active.mustRelease()) {
				active.close();
				boundIt.remove();
			} else if (active.effect.isTrackingTail()) {
				WORLD.add(active);
				boundIt.remove();
			} else if (!active.isAlive()) {
				active.close();
				boundIt.remove();
			} else if (active.owner != null && (!active.owner.isAlive() || active.owner.isRemoved())) {
				active.stopNatural();
				WORLD.add(active);
				boundIt.remove();
			}
		}
		WORLD.removeIf(active -> {
			if (active.mustRelease() || !active.isAlive()) {
				active.close();
				return true;
			}
			return false;
		});
		tickStars(level);
	}

	private static void tickStars(ClientLevel level) {
		var seen = new HashSet<Long>();
		for (var ve : VirtualEntities.data(level).all()) {
			if (ve instanceof MagicStarVirtualEntity star && !star.isRemoved()) {
				long id = star.id();
				seen.add(id);
				var existing = STARS.get(id);
				if (existing == null || !existing.effect.isAlive()) {
					if (existing != null) {
						existing.close();
					}
					var created = spawnStar(level, star);
					if (created != null) {
						STARS.put(id, created);
					}
				}
			}
		}
		var it = STARS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			if (!seen.contains(entry.getKey())) {
				entry.getValue().close();
				it.remove();
			}
		}
	}

	public static void applyCameraShake(ViewportEvent.ComputeCameraAngles event) {
		var minecraft = Minecraft.getInstance();
		if (minecraft.level == null || shakeDurationTicks <= 0) {
			return;
		}
		double elapsed = (minecraft.level.getGameTime() - shakeStartTick) + event.getPartialTick();
		if (elapsed < 0.0 || elapsed >= shakeDurationTicks) {
			return;
		}
		float decay = (float) Math.pow(1.0 - elapsed / shakeDurationTicks, 1.6);
		float amp = shakePower * decay;
		event.setPitch(event.getPitch() + Mth.sin((float) (elapsed * 3.1)) * 1.15F * amp);
		event.setYaw(event.getYaw() + Mth.sin((float) (elapsed * 2.3 + 1.1)) * 0.75F * amp);
		event.setRoll(event.getRoll() + Mth.sin((float) (elapsed * 2.7 + 2.2)) * 1.35F * amp);
	}

	public static void clear() {
		BOUND.values().forEach(ActiveEffect::close);
		BOUND.clear();
		WORLD.forEach(ActiveEffect::close);
		WORLD.clear();
		STARS.values().forEach(StarEffect::close);
		STARS.clear();
		shakeStartTick = Long.MIN_VALUE;
		shakeDurationTicks = 0;
		shakePower = 0.0F;
	}

	private static void spawnBound(ClientLevel level, long runtimeId, Identifier fxId, TheQueenOfHatred owner,
	                               float forwardOffset, float yOffset, boolean matchPitch, float scale) {
		retireBound(BOUND.remove(runtimeId));
		var active = createEffect(level, fxId, owner, owner.position(), owner.getYRot(),
				forwardOffset, yOffset, matchPitch, scale);
		if (active != null) {
			if (fxId.equals(FX_ARCANA_CAST) || fxId.equals(FX_CONVERGENT) || fxId.equals(FX_HELIX)
					|| fxId.equals(FX_RAMPAGE_CHARGE) || fxId.equals(FX_CATACLYSM_BEAM)) {
				active.tryStartPhased();
			}
			BOUND.put(runtimeId, active);
		}
	}

	private static void retireBound(@Nullable ActiveEffect active) {
		if (active == null) {
			return;
		}
		if (active.mustRelease()) {
			active.close();
		} else {
			active.stopNatural();
			WORLD.add(active);
		}
	}

	private static void spawnWorld(ClientLevel level, Identifier fxId, TheQueenOfHatred owner,
	                               float forwardOffset, float yOffset, boolean matchPitch, float scale) {
		var active = createEffect(level, fxId, owner, owner.position(), owner.getYRot(),
				forwardOffset, yOffset, matchPitch, scale);
		if (active != null) {
			WORLD.add(active);
		}
	}

	private static void spawnWorldAt(ClientLevel level, Identifier fxId, Vec3 pos, float yawDegrees, float scale) {
		var active = createEffect(level, fxId, null, pos, yawDegrees, 0.0F, 0.0F, false, scale);
		if (active != null) {
			WORLD.add(active);
		}
	}

	private static @Nullable ActiveEffect createEffect(ClientLevel level, Identifier fxId,
	                                                   @Nullable Entity owner, Vec3 fallbackPos, float fallbackYaw,
	                                                   float forwardOffset, float yOffset, boolean matchPitch, float scale) {
		var definition = FXHelper.getCachedFX(fxId);
		if (definition == null) {
			return null;
		}
		PhotonGeoEffect effect;
		try {
			effect = new PhotonGeoEffect(definition, level);
		} catch (RuntimeException failure) {
			Lobecorp.LOGGER.warn("Failed to create Queen Photon effect: {}", fxId, failure);
			return null;
		}
		var active = new ActiveEffect(effect, owner, fallbackPos, fallbackYaw, forwardOffset, yOffset, matchPitch, scale);
		active.anchor(1.0F);
		effect.start();
		if (owner != null) {
			var rootObject = (FXObject) effect.runtime().root;
			var previousFrame = rootObject.getOnUpdateFrame();
			rootObject.setOnUpdateFrame(partial -> {
				if (effect.isAlive()) {
					active.anchor(partial);
				}
				if (previousFrame != null) {
					previousFrame.accept(partial);
				}
			});
		}
		return active;
	}

	private static @Nullable StarEffect spawnStar(ClientLevel level, MagicStarVirtualEntity star) {
		var definition = FXHelper.getCachedFX(FX_MAGIC_STAR);
		if (definition == null) {
			return null;
		}
		PhotonGeoEffect effect;
		try {
			effect = new PhotonGeoEffect(definition, level);
		} catch (RuntimeException failure) {
			return null;
		}
		var wrapper = new StarEffect(effect, star);
		wrapper.anchor(1.0F);
		effect.start();
		var rootObject = (FXObject) effect.runtime().root;
		var previousFrame = rootObject.getOnUpdateFrame();
		rootObject.setOnUpdateFrame(partial -> {
			if (effect.isAlive() && !star.isRemoved()) {
				wrapper.anchor(partial);
			}
			if (previousFrame != null) {
				previousFrame.accept(partial);
			}
		});
		return wrapper;
	}

	private static void triggerCameraShake(ClientLevel level, Vec3 origin, float power, int durationTicks) {
		var minecraft = Minecraft.getInstance();
		var camera = minecraft.gameRenderer.getMainCamera();
		if (!camera.isInitialized()) {
			return;
		}
		double distance = camera.position().distanceTo(origin);
		float attenuation = (float) Math.clamp(1.0 - distance / SHAKE_RANGE, 0.0, 1.0);
		float scaled = power * attenuation;
		if (scaled <= 0.05F) {
			return;
		}
		long now = level.getGameTime();
		float currentRemaining = shakeDurationTicks > 0 && now >= shakeStartTick && now < shakeStartTick + shakeDurationTicks
				? shakePower * (1.0F - (float) (now - shakeStartTick) / shakeDurationTicks) : 0.0F;
		if (scaled >= currentRemaining) {
			shakePower = scaled;
			shakeStartTick = now;
			shakeDurationTicks = durationTicks;
		}
	}

	private static final class ActiveEffect {
		private final PhotonGeoEffect effect;
		private final @Nullable Entity owner;
		private final Vec3 fallbackPos;
		private final float fallbackYaw;
		private final float forwardOffset;
		private final float yOffset;
		private final boolean matchPitch;
		private final float scale;
		private @Nullable PhotonEffectPlayback phasedPlayback;
		private boolean exitRequested;

		private ActiveEffect(PhotonGeoEffect effect, @Nullable Entity owner, Vec3 fallbackPos, float fallbackYaw,
		                     float forwardOffset, float yOffset, boolean matchPitch, float scale) {
			this.effect = effect;
			this.owner = owner;
			this.fallbackPos = fallbackPos;
			this.fallbackYaw = fallbackYaw;
			this.forwardOffset = forwardOffset;
			this.yOffset = yOffset;
			this.matchPitch = matchPitch;
			this.scale = scale;
		}

		private void tryStartPhased() {
			var named = ((PhotonNamedAccess) effect.runtime()).lobecorp$namedRuntime();
			var bloomTarget = Minecraft.getInstance().getMainRenderTarget().getColorTextureView();
			if (named == null || bloomTarget == null) {
				return;
			}
			var library = named.library();
			for (var definition : library.animations()) {
				var plan = PhotonEffectPhasePlan.compile(library, definition);
				if (plan != null) {
					phasedPlayback = named.playPhased(plan, bloomTarget, Map.of());
					return;
				}
			}
		}

		private void anchor(float partial) {
			Vec3 basePos;
			float yaw;
			float pitch = 0.0F;
			if (owner != null && owner.isAlive() && !owner.isRemoved()) {
				basePos = owner.getPosition(partial);
				yaw = Mth.rotLerp(partial, owner.yRotO, owner.getYRot());
				if (matchPitch) {
					pitch = Mth.rotLerp(partial, owner.xRotO, owner.getXRot());
				}
			} else {
				basePos = fallbackPos;
				yaw = fallbackYaw;
			}
			var rotation = new Quaternionf()
					.rotateY((float) Math.toRadians(-yaw))
					.rotateX((float) Math.toRadians(pitch));
			Vec3 pos = basePos.add(0.0, yOffset, 0.0);
			if (forwardOffset != 0.0F) {
				var forward = rotation.transform(new Vector3f(0.0F, 0.0F, forwardOffset));
				pos = pos.add(forward.x, forward.y, forward.z);
			}
			effect.anchor(pos.toVector3f(), rotation, new Vector3f(scale));
		}

		private boolean isAlive() {
			if (phasedPlayback != null && exitRequested && phasedPlayback.released()) {
				effect.stop(false);
			}
			return effect.canAcceptCommands() || effect.isTrackingTail();
		}

		private boolean mustRelease() {
			return Minecraft.getInstance().level != effect.getLevel()
					|| effect.state() == PhotonGeoEffect.State.CLOSED;
		}

		private void stopNatural() {
			if (phasedPlayback != null && !phasedPlayback.released()) {
				exitRequested = true;
				phasedPlayback.requestExit();
				return;
			}
			effect.stop(false);
		}

		private void close() {
			if (phasedPlayback != null) {
				phasedPlayback.release();
				phasedPlayback = null;
			}
			effect.close();
		}
	}

	private static final class StarEffect {
		private final PhotonGeoEffect effect;
		private final MagicStarVirtualEntity star;

		private StarEffect(PhotonGeoEffect effect, MagicStarVirtualEntity star) {
			this.effect = effect;
			this.star = star;
		}

		private void anchor(float partial) {
			var transform = star.renderTransform(partial);
			var pos = transform.matrix().getTranslation(new Vector3d());
			float s = Math.max(0.35F, star.visualScale() * 1.15F);
			effect.anchor(new Vector3f((float) pos.x, (float) pos.y, (float) pos.z), new Quaternionf(), new Vector3f(s));
		}

		private void close() {
			effect.close();
		}
	}
}
