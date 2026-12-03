package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.QueenSkillEffectPayload;
import org.unitego.lobecorp.animation.ILcCustomAnimatable;
import org.unitego.lobecorp.animation.LcAnimationControllerBuilder;
import org.unitego.lobecorp.animation.LcControllerBlendType;
import org.unitego.lobecorp.animation.LcMovementAnimationController;
import org.unitego.lobecorp.animation.LcRotationTransitionMode;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.LcEntityDataSerializers;
import org.unitego.lobecorp.registry.world.entity.state.TheQueenOfHatredStates;
import org.unitego.lobecorp.util.animation.LcAnimationControllerUtil;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.combat.CombatPolicy;
import org.unitego.lobecorp.world.entity.combat.ICombatant;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillHolder;
import org.unitego.lobecorp.world.entity.state.EntityState;
import org.unitego.lobecorp.world.entity.state.IEntityStateHolder;

import java.util.List;

/// 憎恶皇后实体，持有三管血条阶段、双模移动与同步状态，并将行为决策委托给 Brain 与技能系统。
public class TheQueenOfHatred extends PathfinderMob implements GeoEntity, ILcCustomAnimatable, IEntityStateHolder, IEntitySkillHolder, ICombatant {
	/// 坐姿退出动画的淡出时长，单位为 tick。
	public static final int SITTING_FADE_OUT_TICKS = 23;
	public static final int PHASE_ONE = 1;
	public static final int PHASE_TWO = 2;
	public static final int PHASE_THREE = 3;
	/// 一阶段与二阶段最大生命值。
	public static final double PHASE_ONE_MAX_HEALTH = 500.0;
	/// 三阶段最大生命值。
	public static final double PHASE_THREE_MAX_HEALTH = 1400.0;
	/// 转阶段触发的短暂无敌窗口，单位为 tick。
	private static final int PHASE_TRANSITION_INVULN_TICKS = 40;
	/// 眼睛动画重新开始的间隔，单位为 tick。
	private static final int EYE_ANIMATION_INTERVAL_TICKS = 20 * 5;
	/// 同步实体当前姿态与技能状态的数据字段。
	private static final EntityDataAccessor<List<EntityState>> DATA_ENTITY_STATES =
			SynchedEntityData.defineId(TheQueenOfHatred.class, LcEntityDataSerializers.ENTITY_STATES.get());
	private static final EntityDataAccessor<Integer> DATA_PHASE =
			SynchedEntityData.defineId(TheQueenOfHatred.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_HOVERING =
			SynchedEntityData.defineId(TheQueenOfHatred.class, EntityDataSerializers.BOOLEAN);
	private static final String PHASE_SAVE_KEY = "Phase";
	/// 三阶段相对基础 500 生命的增量修饰符，使最终生命上限为 1400。
	private static final double PHASE_THREE_MAX_HEALTH_BONUS = PHASE_THREE_MAX_HEALTH - PHASE_ONE_MAX_HEALTH;
	private static final Identifier PHASE_THREE_MAX_HEALTH_ID = Lobecorp.id("queen_phase_three_max_health");
	/// 二阶段起基础攻击属性提升 25%，不重复叠加，存档加载后重建。
	private static final double PHASE_TWO_ATTACK_DAMAGE_BONUS = 0.25;
	private static final Identifier PHASE_TWO_ATTACK_DAMAGE_ID = Lobecorp.id("queen_phase_two_attack_damage");
	private static final Identifier PHASE_THREE_SCALE_ID = Lobecorp.id("queen_phase_three_scale");
	/// 坐姿碰撞箱的高度，单位为方块。
	private static final float SITTING_COLLISION_HEIGHT = 1.4F;
	/// 三阶段蛇形怪物形态的碰撞箱尺寸，单位为方块。
	private static final float SNAKE_COLLISION_WIDTH = 1.6F;
	private static final float SNAKE_COLLISION_HEIGHT = 2.4F;
	/// 坐姿等非移动动画切换的过渡时长，单位为 tick。
	private static final int LOCOMOTION_ANIMATION_TRANSITION_TICKS = 2;
	private static final double HOVER_VELOCITY_LERP = 0.25;
	private static final double HOVER_DRAG = 0.88;
	private static final double HOVER_MOVING_SPEED_SQUARED = 0.0025;
	private final TheQueenOfHatredAi ai = new TheQueenOfHatredAi();
	private final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);
	private final LcMovementAnimationController movement = new LcMovementAnimationController();
	private float skillLockedYRot;
	private float skillLockedYHeadRot;
	private float skillLockedYBodyRot;
	private boolean entityStatesInitialized;
	private int phaseTransitionInvulnTicks;
	private final PhaseDamageScope phaseDamage = new PhaseDamageScope();
	private Vec3 hoverWantedVelocity = Vec3.ZERO;

	public TheQueenOfHatred(Level level) {
		this(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get(), level);
	}

	public TheQueenOfHatred(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
		EntitySkillUtil.initialize(this);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, PHASE_ONE_MAX_HEALTH)
				.add(Attributes.ATTACK_DAMAGE, 8.0)
				.add(LcAttributes.DAMAGE_TAKEN_MULTIPLIER)
				.add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.FOLLOW_RANGE, 40.0)
				.add(Attributes.FLYING_SPEED, 0.6)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(LcAttributes.ENTITY_SKILL_COOLDOWN_MULTIPLIER, 1.0);
	}

	public void cancelConductorSitting() {
		ai.cancelSitting(this);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_ENTITY_STATES, List.of());
		builder.define(DATA_PHASE, PHASE_ONE);
		builder.define(DATA_HOVERING, false);
		entityStatesInitialized = true;
	}

	@Override
	public void setHealth(float health) {
		if (phaseDamage != null && phaseDamage.interceptLethal(health)) {
			super.setHealth(1.0F);
			return;
		}
		super.setHealth(health);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean bypassesInvulnerability = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
		if (!bypassesInvulnerability && phaseTransitionInvulnTicks > 0) {
			return false;
		}

		boolean shouldInterceptLethal = !bypassesInvulnerability && getPhase() < PHASE_THREE;
		boolean hurt;
		boolean previousInterception = phaseDamage.enter(shouldInterceptLethal);
		try {
			hurt = super.hurtServer(level, source, damage);
		} finally {
			if (phaseDamage.exit(previousInterception) && isAlive()) {
				advancePhase(level);
			}
		}

		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			CombatUtil.recordAttack(this, attacker);
			ai.onHurtBy(this, attacker);
		}

		return hurt;
	}

	static final class PhaseDamageScope {
		private int depth;
		private boolean interceptingPhaseLethal;
		private boolean pendingPhaseAdvance;

		boolean enter(boolean shouldInterceptLethal) {
			boolean previousInterception = interceptingPhaseLethal;
			interceptingPhaseLethal = shouldInterceptLethal;
			depth++;
			return previousInterception;
		}

		boolean interceptLethal(float health) {
			if (interceptingPhaseLethal && health <= 0.0F) {
				pendingPhaseAdvance = true;
				return true;
			}

			return false;
		}

		boolean exit(boolean previousInterception) {
			interceptingPhaseLethal = previousInterception;
			if (--depth != 0) {
				return false;
			}

			boolean advance = pendingPhaseAdvance;
			pendingPhaseAdvance = false;
			return advance;
		}
	}

	public int getPhase() {
		return getEntityData().get(DATA_PHASE);
	}

	/// 二阶段起持续生效的技能和表现资格，包含三阶段。
	public boolean isPhaseTwo() {
		return getPhase() >= PHASE_TWO;
	}

	public boolean isPhaseThree() {
		return getPhase() >= PHASE_THREE;
	}

	public boolean isHovering() {
		return getEntityData().get(DATA_HOVERING);
	}

	public void setHovering(boolean hovering) {
		boolean wasHovering = isHovering();
		if (wasHovering == hovering) {
			return;
		}
		getEntityData().set(DATA_HOVERING, hovering);
		setNoGravity(hovering);
		resetFallDistance();
		if (hovering) {
			getNavigation().stop();
		} else {
			hoverWantedVelocity = Vec3.ZERO;
		}
	}

	public void setHoverVelocity(Vec3 velocity) {
		hoverWantedVelocity = velocity;
	}

	public void emitCallout(TheQueenOfHatredCallouts.CalloutEvent event, LivingEntity target, boolean force) {
		ai.callouts().emit(this, event, target, force);
	}

	public boolean isInPhaseTransitionInvulnerability() {
		return phaseTransitionInvulnTicks > 0;
	}

	private void advancePhase(ServerLevel level) {
		int currentPhase = getPhase();
		if (currentPhase >= PHASE_THREE) {
			return;
		}

		int nextPhase = currentPhase + 1;
		getEntityData().set(DATA_PHASE, nextPhase);
		applyPhaseAttributes();
		super.setHealth(getMaxHealth());
		refreshDimensions();
		phaseTransitionInvulnTicks = PHASE_TRANSITION_INVULN_TICKS;
		EntitySkillUtil.forceCancelSkill(this);
		QueenSkillEffectPayload.send(level, QueenSkillEffectPayload.Kind.PHASE_CORROSION,
				position(), getYRot(), nextPhase >= PHASE_THREE ? 1.35F : 1.0F);
		ai.onPhaseChanged(this, level, nextPhase);
	}

	private void applyPhaseAttributes() {
		var attackDamage = getAttribute(Attributes.ATTACK_DAMAGE);
		if (isPhaseTwo() && attackDamage != null && !attackDamage.hasModifier(PHASE_TWO_ATTACK_DAMAGE_ID)) {
			attackDamage.addTransientModifier(new AttributeModifier(PHASE_TWO_ATTACK_DAMAGE_ID,
					PHASE_TWO_ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}

		var maxHealth = getAttribute(Attributes.MAX_HEALTH);
		if (getPhase() == PHASE_THREE && maxHealth != null && !maxHealth.hasModifier(PHASE_THREE_MAX_HEALTH_ID)) {
			maxHealth.addPermanentModifier(new AttributeModifier(PHASE_THREE_MAX_HEALTH_ID,
					PHASE_THREE_MAX_HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE));
		}

		var scale = getAttribute(Attributes.SCALE);
		if (scale != null && scale.hasModifier(PHASE_THREE_SCALE_ID)) {
			scale.removeModifier(PHASE_THREE_SCALE_ID);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt(PHASE_SAVE_KEY, getPhase());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		getEntityData().set(DATA_PHASE, Math.clamp(input.read(PHASE_SAVE_KEY, Codec.INT).orElse(PHASE_ONE),
				PHASE_ONE, PHASE_THREE));
		applyPhaseAttributes();
		setHovering(false);
	}

	public boolean isHatedTarget(LivingEntity target) {
		return CombatUtil.wantsTarget(this, target);
	}

	@Override
	public CombatPolicy getCombatPolicy() {
		return isPhaseTwo() ? CombatPolicy.INDISCRIMINATE : CombatPolicy.HOSTILES_AND_ATTACKERS;
	}

	@Override
	public boolean acceptsConductorControl() {
		return false;
	}

	public void lockSkillFacing() {
		skillLockedYRot = getYRot();
		skillLockedYHeadRot = getYHeadRot();
		skillLockedYBodyRot = yBodyRot;
	}

	public void restoreSkillFacing() {
		EntityFacingUtil.turn(this, skillLockedYRot, skillLockedYHeadRot, skillLockedYBodyRot);
	}

	protected TheQueenOfHatredAi ai() {
		return ai;
	}

	@Override
	public List<EntityState> getEntityStates() {
		return getEntityData().get(DATA_ENTITY_STATES);
	}

	@Override
	public void setEntityStates(List<EntityState> states) {
		boolean hadSittingDimensions = hasSittingDimensions();
		getEntityData().set(DATA_ENTITY_STATES, List.copyOf(states), true);
		if (hadSittingDimensions != hasSittingDimensions()) {
			refreshDimensions();
		}
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_ENTITY_STATES.equals(accessor) || DATA_PHASE.equals(accessor)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		EntityDimensions dimensions = super.getDefaultDimensions(pose);
		if (isPhaseThree()) {
			return EntityDimensions.scalable(SNAKE_COLLISION_WIDTH, SNAKE_COLLISION_HEIGHT);
		}
		return hasSittingDimensions()
				? EntityDimensions.scalable(dimensions.width(), SITTING_COLLISION_HEIGHT)
				: dimensions;
	}

	protected boolean isSitting() {
		return entityStatesInitialized && (hasEntityState(TheQueenOfHatredStates.SITTING)
				|| hasEntityState(TheQueenOfHatredStates.SITTING_EDGE));
	}

	protected boolean isSittingEdge() {
		return entityStatesInitialized && (hasEntityState(TheQueenOfHatredStates.SITTING_EDGE)
				|| hasEntityState(TheQueenOfHatredStates.SITTING_EDGE_FADE_OUT));
	}

	protected boolean isSittingFadeOut() {
		return entityStatesInitialized && (hasEntityState(TheQueenOfHatredStates.SITTING_FADE_OUT)
				|| hasEntityState(TheQueenOfHatredStates.SITTING_EDGE_FADE_OUT));
	}

	protected boolean isSittingOrFadingOut() {
		return isSitting() || isSittingFadeOut();
	}

	protected void applySittingEdgeFacing(float yaw) {
		setYRot(yaw);
		yBodyRot = yaw;
	}

	private boolean hasSittingDimensions() {
		return isSittingOrFadingOut();
	}

	@Override
	public void travel(Vec3 travelVector) {
		if (isSittingOrFadingOut() || EntitySkillUtil.isMovementLocked(this)) {
			setDeltaMovement(Vec3.ZERO);
			return;
		}

		if (isHovering()) {
			Vec3 current = getDeltaMovement();
			Vec3 next = current.lerp(hoverWantedVelocity, HOVER_VELOCITY_LERP);
			setDeltaMovement(next);
			move(MoverType.SELF, next);
			setDeltaMovement(getDeltaMovement().scale(HOVER_DRAG));
			resetFallDistance();
			calculateEntityAnimation(false);
			return;
		}

		super.travel(travelVector);
	}

	@Override
	protected void tickHeadTurn(float yBodyRotT) {
		if (EntitySkillUtil.isMovementLocked(this)) {
			EntityFacingUtil.turn(this, getYRot());
			return;
		}

		if (!isSittingEdge()) {
			super.tickHeadTurn(yBodyRotT);
			return;
		}

		if (!level().isClientSide()) {
			setYRot(ai.sittingEdgeFacingYaw());
		}

		setYBodyRot(getYRot());
		clampHeadRotationToBody();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (phaseTransitionInvulnTicks > 0) {
			phaseTransitionInvulnTicks--;
		}
		getBrain().tick(level, this);
		ai.updateActivity(this);
		ai.tick(this);
		super.customServerAiStep(level);
		if (EntitySkillUtil.isMovementLocked(this)) {
			restoreSkillFacing();
		}

		if (ai.sittingEdgeFacingLocked()) {
			getMoveControl().setWait();
			ai.applySittingEdgeFacing(this);
		}
	}

	@Override
	public void die(DamageSource damageSource) {
		ai.onRemoved(this);
		super.die(damageSource);
	}

	@Override
	public void remove(RemovalReason reason) {
		ai.onRemoved(this);
		super.remove(reason);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(LcAnimationControllerUtil.withDistanceLod(LcAnimationControllerUtil.withoutInitialFadeIn(new LcAnimationControllerBuilder<TheQueenOfHatred>("locomotion",
				LOCOMOTION_ANIMATION_TRANSITION_TICKS, state -> {
			if (isSittingFadeOut()) {
				movement.reset();
				return PlayState.STOP;
			}

			boolean cancelledSittingAnimation = !isSitting()
					&& (state.controller().getCurrentRawAnimation() == TheQueenOfHatredAnim.SIT_SEQUENCE.getAnimation()
					|| state.controller().getCurrentRawAnimation() == TheQueenOfHatredAnim.SIT_SEQUENCE_2.getAnimation());
			state.controller().setTransitionTicks(
					cancelledSittingAnimation ? 0 : LOCOMOTION_ANIMATION_TRANSITION_TICKS);
			if (isSitting()) {
				movement.reset();
				state.setControllerSpeed(1);
				return state.setAndContinue((isSittingEdge()
						? TheQueenOfHatredAnim.SIT_SEQUENCE_2
						: TheQueenOfHatredAnim.SIT_SEQUENCE).getAnimation());
			}

			movement.update(this, state.renderState().getPartialTick());
			if (isPhaseThree()) {
				state.setControllerSpeed(movement.moving() ? 1.25F : 1.0F);
				return state.setAndContinue((movement.moving()
						? TheQueenOfHatredAnim.SNAKE_MOVE
						: TheQueenOfHatredAnim.SNAKE_IDLE).getAnimation());
			}

			if (isHovering()) {
				state.setControllerSpeed(1);
				boolean hoverMoving = movement.moving()
						|| getDeltaMovement().horizontalDistanceSqr() > HOVER_MOVING_SPEED_SQUARED;
				return state.setAndContinue((hoverMoving
						? TheQueenOfHatredAnim.FLY
						: TheQueenOfHatredAnim.HOVER).getAnimation());
			}

			if (!movement.moving()) {
				state.setControllerSpeed(1);
				return state.setAndContinue((isPhaseTwo()
						? TheQueenOfHatredAnim.IDLE_2
						: TheQueenOfHatredAnim.IDLE).getAnimation());
			}

			float speed = (float) (getAttributeBaseValue(Attributes.MOVEMENT_SPEED) + movement.speed());
			state.setControllerSpeed((isPhaseTwo() ? 0.65F : 0.5F) + speed);
			return state.setAndContinue(TheQueenOfHatredAnim.WALK.getAnimation());
		}).blendType(LcControllerBlendType.ADDITIVE)
				.movement(LcMovementAnimationController.TRANSITION_TICKS, TheQueenOfHatredAnim.IDLE.getAnimation(),
						TheQueenOfHatredAnim.WALK.getAnimation())
				.fadeOutTicks(SITTING_FADE_OUT_TICKS)
				.shortestRotationTransitions()
				.build())));

		controllers.add(LcAnimationControllerUtil.withDistanceLod(new LcAnimationControllerBuilder<TheQueenOfHatred>("eyes", 1, state -> {
			if (isPhaseThree() || tickCount % EYE_ANIMATION_INTERVAL_TICKS == 0) {
				return PlayState.STOP;
			}

			return state.setAndContinue(TheQueenOfHatredAnim.EYES.getAnimation());
		}).blendType(LcControllerBlendType.MASK)
				.fadeOutTicks(0)
				.fadeInTicks(0)
				.fadeInTransitionMode(LcTransitionMode.SEQUENTIAL)
				.fadeOutTransitionMode(LcTransitionMode.SEQUENTIAL)
				.rotationTransitionMode(LcRotationTransitionMode.SHORTEST_PATH)
				.build()));

		controllers.add(LcAnimationControllerUtil.withDistanceLod(new LcAnimationControllerBuilder<TheQueenOfHatred>("action", 2, _ -> PlayState.STOP)
				.blendType(LcControllerBlendType.OVERRIDE)
				.animationTransitionMode(LcTransitionMode.OVERLAP)
				.shortestRotationTransitions()
				.triggerableAnim(TheQueenOfHatredAnim.DISPEL.name(), TheQueenOfHatredAnim.DISPEL.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SWEEP.name(), TheQueenOfHatredAnim.SWEEP.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SPIN.name(), TheQueenOfHatredAnim.SPIN.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.AIM.name(), TheQueenOfHatredAnim.AIM.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.AIM_2.name(), TheQueenOfHatredAnim.AIM_2.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.BLINK.name(), TheQueenOfHatredAnim.BLINK.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.TELEPORT.name(), TheQueenOfHatredAnim.TELEPORT.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.KISS.name(), TheQueenOfHatredAnim.KISS.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SPELL.name(), TheQueenOfHatredAnim.SPELL.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.ATTACK.name(), TheQueenOfHatredAnim.ATTACK.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.ATTACK_2.name(), TheQueenOfHatredAnim.ATTACK_2.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.REST.name(), TheQueenOfHatredAnim.REST.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.TOSS.name(), TheQueenOfHatredAnim.TOSS.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SNAKE_IDLE_ALT.name(), TheQueenOfHatredAnim.SNAKE_IDLE_ALT.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SNAKE_SLEEP.name(), TheQueenOfHatredAnim.SNAKE_SLEEP.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SNAKE_CHARGE.name(), TheQueenOfHatredAnim.SNAKE_CHARGE.getAnimation())
				.triggerableAnim(TheQueenOfHatredAnim.SNAKE_LASER.name(), TheQueenOfHatredAnim.SNAKE_LASER.getAnimation())
				.build()));
	}

	/// 技能回调驱动的动作入口：服务端仅取消坐姿，动画触发只由客户端技能同步回调本地执行，避免与 GeckoLib 触发包重复。
	public void playActionAnimation(TheQueenOfHatredAnim animation) {
		if (level().isClientSide()) {
			playCustomAnimation("action", animation.name());
		} else {
			cancelConductorSitting();
		}
	}

	/// 技能回调驱动的停止入口，仅在客户端技能同步回调中本地停止。
	public void stopActionAnimation() {
		if (level().isClientSide()) {
			stopCustomAnimation("action", null);
		}
	}

	/// 纯服务端非技能 AI 动作入口，通过 GeckoLib 同步触发。
	protected void playServerActionAnimation(TheQueenOfHatredAnim animation) {
		if (!level().isClientSide()) {
			cancelConductorSitting();
			playCustomAnimation("action", animation.name());
		}
	}

	/// 纯服务端非技能 AI 停止入口，通过 GeckoLib 同步停止。
	protected void stopServerActionAnimation() {
		if (!level().isClientSide()) {
			stopCustomAnimation("action", null);
		}
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animatableInstanceCache;
	}

	@Override
	protected Brain<TheQueenOfHatred> makeBrain(Brain.Packed packedBrain) {
		return TheQueenOfHatredAi.makeBrain(this, packedBrain);
	}

	@Override
	public Brain<TheQueenOfHatred> getBrain() {
		return (Brain<TheQueenOfHatred>) super.getBrain();
	}
}
