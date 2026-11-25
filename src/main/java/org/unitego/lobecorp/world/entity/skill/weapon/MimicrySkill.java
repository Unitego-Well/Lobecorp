package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Quaternionf;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxBinding;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.hitbox.AnimationHitboxes;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.MultiStageBasicSkill;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import static org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions.*;

public class MimicrySkill extends EntitySkill<Player> {
	public static final Identifier ATTACK_PRESS = Lobecorp.id("mimicry/attack_press");
	public static final Identifier ATTACK_RELEASE = Lobecorp.id("mimicry/attack_release");
	public static final Identifier ATTACK_CANCEL = Lobecorp.id("mimicry/attack_cancel");
	public static final Identifier GUARD_RELEASE = Lobecorp.id("mimicry/guard_release");
	private static final TypedDataKey<Action> ACTION = TypedDataKey.create();
	private static final int GUARD_TICKS = 20;
	private static final int PERFECT_GUARD_TICKS = 10;
	private static final int GUARD_COOLDOWN_TICKS = 60;
	private static final double CHARGE_TIME = 12 / 24.0;
	private static final double HEAVY_START = 21 / 24.0;
	private static final double PUSH_RANGE = 0.3;
	private static final double PUSH_DAMAGE = 0.25;
	private static final double END_TOLERANCE = 0.00001;
	private static final BoxSize BLADE = new BoxSize(0.7, 0.7, 2.2);
	private static final LcTransform BLADE_OFFSET = new LcTransform(new Vec3(0, 0, 0.85),
			new Quaternionf(), new Vec3(1, 1, 1));
	private final boolean startsInGuard;

	public MimicrySkill(Properties properties, boolean startsInGuard) {
		super(properties);
		this.startsInGuard = startsInGuard;
	}

	public static void incoming(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || !(event.getEntity() instanceof Player player) || player.level().isClientSide()
				|| event.getAmount() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_SHIELD)
				|| event.getSource().getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
			return;
		}
		var position = event.getSource().getSourcePosition();
		if (position == null) {
			return;
		}
		var shield = Items.SHIELD.getDefaultInstance().get(DataComponents.BLOCKS_ATTACKS);
		if (shield == null || shield.resolveBlockedDamage(event.getSource(), event.getAmount(),
				Math.acos(Mth.clamp(facingDot(player, position), -1.0, 1.0))) <= 0) {
			return;
		}
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var action = runtime.getData(ACTION);
			if (action == null || !action.guarding() || !action.source.valid(player)) {
				continue;
			}
			long elapsed = player.level().getGameTime() - action.guardStarted;
			if (elapsed >= GUARD_TICKS) {
				continue;
			}
			if (elapsed < PERFECT_GUARD_TICKS) {
				action.counterReady = true;
				player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(action.source.stack()));
				event.setCanceled(true);
			} else {
				event.setAmount(event.getAmount() * 0.5F);
			}
			return;
		}
	}

	public static void afterHitboxTick(Player player) {
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var action = runtime.getData(ACTION);
			if (action == null || action.animation == null) {
				continue;
			}
			if (action.animation.isStopped()) {
				EntitySkillUtil.cancelRuntime(player, runtime, true);
				continue;
			}
			double time = action.animation.timeSeconds();
			if (action.charging) {
				if (!action.charged && time + END_TOLERANCE >= CHARGE_TIME) {
					action.charged = true;
					action.animation.seek(HEAVY_START);
					action.animation.setPaused(true);
				}
			} else if (action.motion == Motion.GUARD_START && time + END_TOLERANCE >= Motion.GUARD_START.end) {
				play(player, runtime, action, Motion.GUARD_HOLD);
			} else if (!action.guarding() && time + END_TOLERANCE >= action.motion.end) {
				completeAttack(player, runtime, action);
			}
		}
	}

	private static double facingDot(Player player, Vec3 position) {
		var direction = position.subtract(player.position()).multiply(1, 0, 1).normalize();
		return Vec3.directionFromRotation(0, player.getYHeadRot()).dot(direction);
	}

	private static void push(ServerLevel level, Player player, WeaponSkillSource source) {
		var bounds = player.getBoundingBox().inflate(PUSH_RANGE);
		for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds,
				candidate -> EgoWeaponUtil.accepts(player, candidate, source.weapon())
						&& facingDot(player, candidate.position()) >= 0)) {
			damage(player, source, target, PUSH_DAMAGE);
		}
	}

	private static boolean damage(Player player, WeaponSkillSource source, LivingEntity target, double multiplier) {
		return EgoWeaponUtil.scaledDamage(player, target, source.weapon(),
				HandAttackAttributeUtil.damage(player, source.hand()), multiplier, source.stack());
	}

	private static void play(Player player, EntitySkillRuntime<?> runtime, Action action, Motion motion) {
		action.stopPlayback();
		action.motion = motion;
		if (!player.level().isClientSide()) {
			action.animation = LcServerAnimations.play(player, player.getMainArm() == HumanoidArm.LEFT ? motion.left : motion.right);
			if (action.animation == null || action.animation.isStopped()) {
				EntitySkillUtil.cancelRuntime(player, runtime, true);
				return;
			}
			action.animation.setAutomaticStop(false);
		}
	}

	private static void charge(Player player, EntitySkillRuntime<?> runtime, Action action) {
		action.charging = true;
		action.charged = false;
		play(player, runtime, action, Motion.HEAVY);
	}

	private static void completeAttack(Player player, EntitySkillRuntime<?> runtime, Action action) {
		var next = action.motion.next();
		if (action.motion == Motion.COUNTER) {
			if (action.counterFollowUp) {
				attack(player, runtime, action, Motion.COUNTER_FOLLOW_UP);
			} else {
				EntitySkillUtil.endRuntime(runtime, 0);
			}
			return;
		}
		if (action.attackHeld && action.motion.canChargeAfter()) {
			charge(player, runtime, action);
			return;
		}
		if (next == null) {
			EntitySkillUtil.endRuntime(runtime, 0);
			return;
		}
		action.stopPlayback();
		action.motion = null;
		action.next = next;
		action.continueUntil = player.level().getGameTime() + MultiStageBasicSkill.DEFAULT_CONTINUATION_WINDOW_TICKS;
	}

	private static void attack(Player player, EntitySkillRuntime<?> runtime, Action action, Motion motion) {
		action.charging = false;
		action.next = null;
		if (motion != Motion.HEAVY) {
			play(player, runtime, action, motion);
		}
		if (action.animation == null || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		if (motion == Motion.HEAVY) {
			action.animation.seek(HEAVY_START);
			action.animation.setPaused(false);
		}
		var source = action.source;
		EgoWeaponUtil.beginCombat(player, source.weapon());
		ContinuousDamages.report(player, DamageActions.ATTACK, "", 1);
		if (motion == Motion.PUSH) {
			push(level, player, source);
			return;
		}
		var template = new HitboxTemplate(BLADE, entity -> entity instanceof LivingEntity target
				&& EgoWeaponUtil.accepts(player, target, source.weapon()),
				context -> damage(player, source, (LivingEntity) context.target(), motion.damage), HitboxPurpose.MELEE);
		var hitbox = HitboxManager.create(template, level, player.position(), (int) Math.ceil(motion.end * 20) + 2, runtime);
		hitbox.setSource(player);
		String item = player.getMainArm() == HumanoidArm.LEFT ? "left_item" : "right_item";
		action.hitbox = AnimationHitboxes.bind(action.animation, hitbox, item, item, BLADE_OFFSET,
				motion.hitStart, Math.nextUp(motion.hitEnd));
		action.hitbox.setTrajectorySamples(5, true);
	}

	@Override
	public boolean canUse(Player owner, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(owner)
				&& (!startsInGuard || !owner.getCooldowns().isOnCooldown(source.stack()));
	}

	@Override
	public boolean slowsMeleeMovement(EntitySkillRuntime<?> runtime) {
		var action = runtime.getData(ACTION);
		return action != null && action.motion != null;
	}

	@Override
	public boolean isInterruptibleBySkill(Player owner, EntitySkillRuntime<Player> runtime) {
		return true;
	}

	@Override
	public boolean canBeOverridden(Player owner, EntitySkillRuntime<Player> runtime, IEntitySkill<?> replacement) {
		var action = runtime.getData(ACTION);
		return replacement.logic() instanceof MimicrySkill mimicry && mimicry.startsInGuard
				|| action != null && action.motion == null;
	}

	@Override
	public void onWindupStart(Player owner, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		if (source == null) {
			EntitySkillUtil.cancelRuntime(owner, runtime, true);
			return;
		}
		var action = new Action(source);
		runtime.setData(ACTION, action);
		if (startsInGuard) {
			action.guardStarted = owner.level().getGameTime();
			if (!owner.level().isClientSide()) {
				for (var previous : EntitySkillUtil.getActiveSkills(owner)) {
					if (previous != runtime && previous.skill().logic() instanceof MimicrySkill
							&& previous.weaponSource() != null && previous.weaponSource().hand() == source.hand()) {
						EntitySkillUtil.cancelRuntime(owner, previous, true);
					}
				}
				owner.getCooldowns().addCooldown(source.stack(), GUARD_COOLDOWN_TICKS);
			}
			play(owner, runtime, action, Motion.GUARD_START);
		} else {
			action.attackHeld = true;
			charge(owner, runtime, action);
		}
	}

	@Override
	public boolean onControl(Player owner, EntitySkillRuntime<Player> runtime, Identifier control) {
		var action = runtime.getData(ACTION);
		if (action == null) {
			return true;
		}
		if (control.equals(GUARD_RELEASE)) {
			if (action.guarding()) {
				EntitySkillUtil.endRuntime(runtime, 0);
			}
			return true;
		}
		if (control.equals(ATTACK_CANCEL)) {
			action.attackHeld = false;
			if (action.charging) {
				EntitySkillUtil.endRuntime(runtime, 0);
			}
			return true;
		}
		if (control.equals(ATTACK_PRESS)) {
			press(owner, runtime, action);
			return true;
		}
		if (control.equals(ATTACK_RELEASE)) {
			return release(owner, runtime, action);
		}
		return super.onControl(owner, runtime, control);
	}

	private static void press(Player player, EntitySkillRuntime<?> runtime, Action action) {
		if (action.guarding()) {
			if (player.level().getGameTime() - action.guardStarted < GUARD_TICKS) {
				attack(player, runtime, action, action.counterReady ? Motion.COUNTER : Motion.PUSH);
			}
			return;
		}
		if (action.motion == Motion.COUNTER) {
			action.counterFollowUp = true;
			return;
		}
		if (action.motion != null && !action.motion.canChargeAfter()) {
			return;
		}
		action.attackHeld = true;
		if (action.motion == null) {
			charge(player, runtime, action);
		}
	}

	private static boolean release(Player player, EntitySkillRuntime<?> runtime, Action action) {
		boolean held = action.attackHeld || player.getData(LcAttachmentTypes.ITEM_OPERATIONS).pinnedEntry != null;
		action.attackHeld = false;
		if (action.charging && held && action.animation != null) {
			var next = action.next == null || player.level().getGameTime() >= action.continueUntil ? Motion.LIGHT_1 : action.next;
			attack(player, runtime, action, action.charged || action.animation.timeSeconds() + END_TOLERANCE >= CHARGE_TIME
					? Motion.HEAVY : next);
			return true;
		}
		if (held && action.motion == null && action.next != null) {
			attack(player, runtime, action, action.next);
			return true;
		}
		return !held || action.motion == null || action.motion.next() == null;
	}

	@Override
	public void onTick(Player owner, EntitySkillRuntime<Player> runtime) {
		var action = runtime.getData(ACTION);
		if (action != null && (action.guarding() && owner.level().getGameTime() - action.guardStarted >= GUARD_TICKS
				|| action.motion == null && owner.level().getGameTime() >= action.continueUntil)) {
			EntitySkillUtil.endRuntime(runtime, 0);
		}
	}

	@Override
	public void onEnd(Player owner, EntitySkillRuntime<Player> runtime) {
		var action = runtime.removeData(ACTION);
		if (action != null) {
			action.stopPlayback();
		}
	}

	@Override
	public void onCancel(Player owner, EntitySkillRuntime<Player> runtime) {
		onEnd(owner, runtime);
	}

	private enum Motion {
		GUARD_START(MIMICRY_GUARD_START, MIMICRY_GUARD_START_LEFT, 0.25, 0, 0, 0),
		GUARD_HOLD(MIMICRY_GUARD_HOLD, MIMICRY_GUARD_HOLD_LEFT, 0, 0, 0, 0),
		PUSH(MIMICRY_PUSH, MIMICRY_PUSH_LEFT, 0.33333, 0, 0, PUSH_DAMAGE),
		COUNTER(MIMICRY_COUNTER, MIMICRY_COUNTER_LEFT, 0.5, 13 / 36.0, 0.5, 2.5),
		COUNTER_FOLLOW_UP(MIMICRY_COUNTER_FOLLOW_UP, MIMICRY_COUNTER_FOLLOW_UP_LEFT, 0.75, 18 / 36.0, 0.75, 1),
		HEAVY(MIMICRY_HEAVY, MIMICRY_HEAVY_LEFT, 1, HEAVY_START, 1, 2),
		LIGHT_1(MIMICRY_LIGHT_1, MIMICRY_LIGHT_1_LEFT, 0.5, 7 / 24.0, 11 / 24.0, 1),
		LIGHT_2(MIMICRY_LIGHT_2, MIMICRY_LIGHT_2_LEFT, 0.5, 7 / 24.0, 0.5, 1),
		LIGHT_3(MIMICRY_LIGHT_3, MIMICRY_LIGHT_3_LEFT, 0.5, 6 / 24.0, 0.5, 1);

		private final LcAnimationDefinitionRef right;
		private final LcAnimationDefinitionRef left;
		private final double end;
		private final double hitStart;
		private final double hitEnd;
		private final double damage;

		Motion(LcAnimationDefinitionRef right, LcAnimationDefinitionRef left, double end,
		       double hitStart, double hitEnd, double damage) {
			this.right = right;
			this.left = left;
			this.end = end;
			this.hitStart = hitStart;
			this.hitEnd = hitEnd;
			this.damage = damage;
		}

		private Motion next() {
			return switch (this) {
				case LIGHT_1 -> LIGHT_2;
				case LIGHT_2, COUNTER_FOLLOW_UP -> LIGHT_3;
				default -> null;
			};
		}

		private boolean canChargeAfter() {
			return this == LIGHT_1 || this == LIGHT_2 || this == LIGHT_3 || this == COUNTER_FOLLOW_UP;
		}
	}

	private static class Action {
		private final WeaponSkillSource source;
		private Motion motion;
		private Motion next;
		private LcAnimationInstance animation;
		private AnimationHitboxBinding hitbox;
		private long guardStarted;
		private long continueUntil;
		private boolean attackHeld;
		private boolean charging;
		private boolean charged;
		private boolean counterReady;
		private boolean counterFollowUp;

		private Action(WeaponSkillSource source) {
			this.source = source;
		}

		private boolean guarding() {
			return motion == Motion.GUARD_START || motion == Motion.GUARD_HOLD;
		}

		private void stopPlayback() {
			if (hitbox != null) {
				hitbox.close();
				hitbox = null;
			}
			if (animation != null) {
				animation.stop();
				animation = null;
			}
		}
	}
}
