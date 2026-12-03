package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.hitbox.AnimationHitboxes;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.projectile.LoveAndHateStar;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.MultiStageBasicSkill;
import org.unitego.lobecorp.world.hitbox.HitboxHitMode;
import org.unitego.lobecorp.world.hitbox.HitboxHitPolicy;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;

import java.util.List;

public class LoveAndHateAttack {
	private static final TypedDataKey<Playback> PLAYBACK = TypedDataKey.create();
	private static final BoxSize BLADE = new BoxSize(1.2, 1.2, 1.2);
	private static final double TICKS_PER_SECOND = LcAnimationInstance.TICKS_PER_SECOND;
	private static final double TICK_TOLERANCE = 1e-8;

	/// staff_to_pistol 的源帧率用于把素材动作帧换算为基准游戏刻。
	private static final double STAFF_TO_PISTOL_FPS = 48.0;
	private static final int STAFF_TO_PISTOL_LENGTH = 180;
	private static final int SECOND_RECOVERY_END_TICK = 21;
	private static final float STAR_SPREAD_DEGREES = 22.5F;
	private static final List<LcDamageType> STAR_COLOR_PRIORITY = List.of(
			LcDamageType.THE_SOUL, LcDamageType.EROSION, LcDamageType.SPIRIT, LcDamageType.PHYSICS);
	/// 右键基准攻速下同一目标的命中间隔，单位为游戏刻。
	private static final int SPECIAL_HIT_INTERVAL = 2;

	public static void afterHitboxTick(Player player) {
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var playback = runtime.getData(PLAYBACK);
			if (playback == null || runtime.state() == EntitySkillRuntime.SkillState.RECOVERY && playback.fired) {
				continue;
			}

			if (playback.animation.isStopped() || !hasWeapon(player, runtime)) {
				EntitySkillUtil.cancelRuntime(player, runtime, true);
				continue;
			}

			var motion = playback.motion;
			double tick = playback.animation.timeSeconds() * TICKS_PER_SECOND;
			if (!playback.fired && tick + TICK_TOLERANCE >= motion.fireAt) {
				playback.animation.setParameter(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_AIM_PITCH, EntityFacingUtil.headPitch(player));
				fire(player, runtime, playback);
			}

			if (runtime.state() == EntitySkillRuntime.SkillState.ACTIVE && tick + TICK_TOLERANCE >= motion.recoverAt) {
				int recovery = switch (motion) {
					case FIRST -> playback.animation.playerPolicy().transitions().fadeOutTicks();
					case SECOND -> remainingTicks(SECOND_RECOVERY_END_TICK, tick, playback.rate);
					case SPECIAL -> remainingTicks(frameTicks(STAFF_TO_PISTOL_LENGTH), tick, playback.rate);
				};
				EntitySkillUtil.endRuntime(runtime, recovery);
			}
		}
	}

	private static int remainingTicks(double end, double current, double rate) {
		return Math.max(0, (int) Math.ceil((end - current) / rate - TICK_TOLERANCE));
	}

	private static double frameTicks(int frame) {
		return frame * TICKS_PER_SECOND / STAFF_TO_PISTOL_FPS;
	}

	private static boolean hasWeapon(Player player, EntitySkillRuntime<?> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(player);
	}

	private static void begin(Player player, EntitySkillRuntime<Player> runtime, Motion motion) {
		double rate = WeaponTimeScaleUtil.attackSpeed(player, runtime);
		runtime.setTicksLeft(remainingTicks(motion.hitStart, 0, rate));
		var source = runtime.weaponSource();
		if (!(player.level() instanceof ServerLevel level) || source == null) {
			return;
		}

		HumanoidArm arm = source.hand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		boolean mirror = arm == HumanoidArm.LEFT;
		String bone = mirror ? "left_item" : "right_item";
		var animation = LcServerAnimations.playHeld(player, motion.animation(mirror), source.hand(), source.stack());
		if (animation == null || animation.isStopped()) {
			EntitySkillUtil.cancelRuntime(player, runtime, true);
			return;
		}

		animation.setAutomaticStop(false);
		animation.setSpeed(rate);
		animation.setParameter(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_AIM_PITCH, EntityFacingUtil.headPitch(player));
		var policy = animation.playerPolicy();
		var transition = policy.transitions();
		animation.setPlayerPolicy(policy.withFadeTicks(remainingTicks(transition.fadeInTicks(), 0, rate),
				remainingTicks(transition.fadeOutTicks(), 0, rate)));
		runtime.setData(PLAYBACK, new Playback(motion, animation, rate));
		EgoWeaponUtil.beginCombat(player, source.weapon());
		ContinuousDamages.report(player, DamageActions.ATTACK, "", 1);
		var template = new HitboxTemplate(BLADE,
				entity -> entity instanceof LivingEntity target && !CombatUtil.isAllied(player, target)
						&& CombatUtil.canTarget(player, target), context -> {
					if (!hasWeapon(player, runtime) || !(context.target() instanceof LivingEntity target)) {
						return false;
					}

					var damage = player.damageSources().playerAttack(player);
					damage.lobecorp$setLcDamageType(LcDamageType.PHYSICS);
					damage.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
					damage.addBypassesCooldow();
					float amount = EgoWeaponUtil.modifiedDamage(player, source.weapon(), source.stack(),
							HandAttackAttributeUtil.damage(player, source.hand()));
					return DamageParticles.hurtAt(level, target, damage.lobecorp$forHitbox(context.position(), true),
							amount, context.position(), true);
				}, HitboxPurpose.MELEE);
		var hitbox = HitboxManager.create(template, level, player.position(), remainingTicks(motion.hitEnd, 0, rate) + 2, runtime);
		hitbox.setSource(player);
		if (motion == Motion.SPECIAL) {
			int interval = (int) Math.floor(SPECIAL_HIT_INTERVAL / rate);
			var mode = interval == 0 ? HitboxHitMode.EVERY_TICK : HitboxHitMode.INTERVAL;
			hitbox.setHitPolicy(new HitboxHitPolicy(mode, interval, 5, -1));
		}

		AnimationHitboxes.bind(animation, hitbox, bone, null, LcTransform.identity(),
				motion.hitStart / TICKS_PER_SECOND, motion.hitEnd / TICKS_PER_SECOND).setTrajectorySamples(4, true);
	}

	private static void fire(Player player, EntitySkillRuntime<?> runtime, Playback playback) {
		var source = runtime.weaponSource();
		if (source == null || !source.valid(player) || !(player.level() instanceof ServerLevel level)) {
			return;
		}

		playback.fired = true;
		float amount = EgoWeaponUtil.modifiedDamage(player, source.weapon(), source.stack(),
				HandAttackAttributeUtil.damage(player, source.hand()));
		float yaw = player.getYRot();

		var bounds = player.getBoundingBox();
		var arm = source.hand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		double side = bounds.getXsize() * (arm == HumanoidArm.LEFT ? 0.5 : -0.5);
		var origin = bounds.getCenter().add(new Vec3(side, 0, 0).yRot(-yaw * Mth.DEG_TO_RAD));
		float pitch = EntityFacingUtil.headPitch(player);
		LoveAndHateStar.fire(level, player, origin, Vec3.directionFromRotation(pitch, yaw), amount,
				resolveStarColor(source.stack().get(LcDataComponents.WEAPON_DAMAGE_TYPES), player.getRandom()), source.stack());
		if (playback.motion == Motion.SPECIAL) {
			LoveAndHateStar.fire(level, player, origin, Vec3.directionFromRotation(pitch - STAR_SPREAD_DEGREES, yaw), amount,
					resolveStarColor(source.stack().get(LcDataComponents.WEAPON_DAMAGE_TYPES), player.getRandom()), source.stack());
			LoveAndHateStar.fire(level, player, origin, Vec3.directionFromRotation(pitch + STAR_SPREAD_DEGREES, yaw), amount,
					resolveStarColor(source.stack().get(LcDataComponents.WEAPON_DAMAGE_TYPES), player.getRandom()), source.stack());
		}
	}

	public static LcDamageType resolveStarColor(@Nullable WeaponDamageTypes types, RandomSource random) {
		if (types == null) {
			return LcDamageType.PHYSICS;
		}

		var colors = types.select(random);
		for (var color : STAR_COLOR_PRIORITY) {
			if (colors.contains(color)) {
				return color;
			}
		}

		return colors.getFirst();
	}

	private static void finish(EntitySkillRuntime<Player> runtime) {
		var playback = runtime.removeData(PLAYBACK);
		if (playback != null) {
			playback.animation.stop();
		}
	}

	public static class Combo extends MultiStageBasicSkill<Player> {
		public Combo(Properties properties) {
			super(properties, 2);
		}

		@Override
		public boolean allowsMeleeApproach() {
			return false;
		}

		@Override
		public boolean canUse(Player owner, EntitySkillRuntime<Player> runtime) {
			return hasWeapon(owner, runtime);
		}

		@Override
		public boolean ordinaryWeaponRecovery(EntitySkillRuntime<?> runtime) {
			return runtime.sequenceStage() == 0;
		}

		@Override
		public void onWindupStart(Player owner, EntitySkillRuntime<Player> runtime) {
			begin(owner, runtime, runtime.sequenceStage() == 0 ? Motion.FIRST : Motion.SECOND);
		}

		@Override
		public void onRecoveryEnd(Player owner, EntitySkillRuntime<Player> runtime) {
			finish(runtime);
		}

		@Override
		public void onCancel(Player owner, EntitySkillRuntime<Player> runtime) {
			finish(runtime);
		}
	}

	public static class Special extends EntitySkill<Player> {
		public Special(Properties properties) {
			super(properties);
		}

		@Override
		public boolean allowsMeleeApproach() {
			return false;
		}

		@Override
		public boolean canUse(Player owner, EntitySkillRuntime<Player> runtime) {
			return hasWeapon(owner, runtime);
		}

		@Override
		public void onWindupStart(Player owner, EntitySkillRuntime<Player> runtime) {
			begin(owner, runtime, Motion.SPECIAL);
		}

		@Override
		public void onRecoveryEnd(Player owner, EntitySkillRuntime<Player> runtime) {
			finish(runtime);
		}

		@Override
		public void onCancel(Player owner, EntitySkillRuntime<Player> runtime) {
			finish(runtime);
		}
	}

	private enum Motion {
		FIRST(11, 14, 14, 8),
		SECOND(5, 12, 12, 8),
		SPECIAL(frameTicks(29), frameTicks(60), frameTicks(159), frameTicks(121));

		private final double hitStart;
		private final double hitEnd;
		private final double recoverAt;
		private final double fireAt;

		Motion(double hitStart, double hitEnd, double recoverAt, double fireAt) {
			this.hitStart = hitStart;
			this.hitEnd = hitEnd;
			this.recoverAt = recoverAt;
			this.fireAt = fireAt;
		}

		private LcAnimationDefinitionRef animation(boolean mirror) {
			return switch (this) {
				case FIRST -> mirror ? EgoWeaponAnimationDefinitions.LOVE_AND_HATE_FIRST_LEFT : EgoWeaponAnimationDefinitions.LOVE_AND_HATE_FIRST;
				case SECOND -> mirror ? EgoWeaponAnimationDefinitions.LOVE_AND_HATE_SECOND_LEFT : EgoWeaponAnimationDefinitions.LOVE_AND_HATE_SECOND;
				case SPECIAL -> mirror ? EgoWeaponAnimationDefinitions.LOVE_AND_HATE_SPECIAL_LEFT : EgoWeaponAnimationDefinitions.LOVE_AND_HATE_SPECIAL;
			};
		}
	}

	private static class Playback {
		private final Motion motion;
		private final LcAnimationInstance animation;
		private final double rate;
		private boolean fired;

		private Playback(Motion motion, LcAnimationInstance animation, double rate) {
			this.motion = motion;
			this.animation = animation;
			this.rate = rate;
		}
	}
}
