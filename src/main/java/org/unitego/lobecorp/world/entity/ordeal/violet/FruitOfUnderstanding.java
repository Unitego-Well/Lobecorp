package org.unitego.lobecorp.world.entity.ordeal.violet;

import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.animation.ILcCustomAnimatable;
import org.unitego.lobecorp.animation.LcAnimationControllerBuilder;
import org.unitego.lobecorp.animation.LcMovementAnimationController;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.skill.VioletOrdealSkills;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.combat.CombatPolicy;
import org.unitego.lobecorp.world.entity.combat.ICombatant;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitSelfDestructSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillHolder;

@SuppressWarnings("resource")
public class FruitOfUnderstanding extends PathfinderMob implements IVioletOrdeal, Enemy,
		ILcCustomAnimatable, IEntitySkillHolder, ICombatant {
	private static final int SELF_DESTRUCT_ATTACK_COUNT = 3;
	private static final float SELF_DESTRUCT_ADVANCE_CHANCE = 0.3F;
	private static final EntityDataAccessor<Integer> DATA_ATTACKS_REMAINING =
			SynchedEntityData.defineId(FruitOfUnderstanding.class, EntityDataSerializers.INT);
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private final LcMovementAnimationController movement = new LcMovementAnimationController();
	private long nextWalkSound;

	public FruitOfUnderstanding(EntityType<? extends FruitOfUnderstanding> type, Level level) {
		super(type, level);
		EntitySkillUtil.initialize(this);
		EntitySkillUtil.setCooldown(this, VioletOrdealSkills.FRUIT_BULLETS.get(), 100);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 190.0)
				.add(Attributes.ATTACK_DAMAGE, 3.0)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.ATTACK_KNOCKBACK, 0.0)
				.add(LcAttributes.PHYSICS_VULNERABLE, 1.0)
				.add(LcAttributes.SPIRIT_VULNERABLE, 1.5)
				.add(LcAttributes.EROSION_VULNERABLE, 1.0)
				.add(LcAttributes.THE_SOUL_VULNERABLE, 1.0);
	}

	@Override
	protected void registerGoals() {
		FruitOfUnderstandingAi.registerGoals(this);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.@NonNull Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_ATTACKS_REMAINING, SELF_DESTRUCT_ATTACK_COUNT);
	}

	public boolean readyToSelfDestruct() {
		return getEntityData().get(DATA_ATTACKS_REMAINING) <= 0;
	}

	public void onSuccessfulAttack() {
		int attacksRemaining = getEntityData().get(DATA_ATTACKS_REMAINING);
		if (!level().isClientSide() && attacksRemaining > 0 && random.nextFloat() < SELF_DESTRUCT_ADVANCE_CHANCE) {
			getEntityData().set(DATA_ATTACKS_REMAINING, attacksRemaining - 1);
		}
	}

	public void resetSelfDestruct() {
		getEntityData().set(DATA_ATTACKS_REMAINING, SELF_DESTRUCT_ATTACK_COUNT);
	}

	@Override
	public boolean hurtServer(@NonNull ServerLevel level, @NonNull DamageSource source, float amount) {
		float previousHealth = getHealth();
		boolean accepted = super.hurtServer(level, source, amount);
		if (accepted) {
			if (isAlive() && source.getEntity() instanceof LivingEntity) {
				FruitSelfDestructSkill.recordDamage(this, Math.max(0, previousHealth - getHealth()));
			} else if (previousHealth > 0 && isDeadOrDying() && !isSilent()) {
				CombatPresentationPayload.send(level, Kind.FRUIT_DEATH, position());
			}
		}

		return accepted;
	}

	@Override
	protected void playStepSound(@NonNull BlockPos position, @NonNull BlockState block) {
		if (level() instanceof ServerLevel level && level.getGameTime() >= nextWalkSound) {
			if (!isSilent()) {
				CombatPresentationPayload.send(level, Kind.FRUIT_STEP, position());
			}
			nextWalkSound = level.getGameTime() + 60;
		}
	}

	@Override
	protected SoundEvent getDeathSound() {
		return null;
	}

	@Override
	protected void addAdditionalSaveData(@NonNull ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("AttacksRemaining", getEntityData().get(DATA_ATTACKS_REMAINING));
	}

	@Override
	protected void readAdditionalSaveData(@NonNull ValueInput input) {
		super.readAdditionalSaveData(input);
		getEntityData().set(DATA_ATTACKS_REMAINING,
				Math.clamp(input.getIntOr("AttacksRemaining", SELF_DESTRUCT_ATTACK_COUNT), 0, SELF_DESTRUCT_ATTACK_COUNT));
	}

	@Override
	public CombatPolicy getCombatPolicy() {
		return CombatPolicy.ALL_NON_ALLIES;
	}

	@Override
	public boolean isNaturalCombatAlly(Entity entity) {
		return isCamp(entity);
	}

	@Override
	public boolean isValidTarget(Entity entity) {
		return CombatUtil.wantsTarget(this, entity);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	public void playAction(String clip) {
		if (level().isClientSide()) {
			playCustomAnimation("main", clip);
		}
	}

	public void stopAction() {
		if (level().isClientSide()) {
			stopCustomAnimation("main", null);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new LcAnimationControllerBuilder<FruitOfUnderstanding>("main", 3,
				state -> {
					movement.update(this, state.renderState().getPartialTick());
					state.setControllerSpeed(1);
					return state.setAndContinue(movement.moving() ? WALK : IDLE);
				})
				.movement(LcMovementAnimationController.TRANSITION_TICKS, IDLE, WALK)
				.shortestRotationTransitions()
				.triggerableAnim("normal_attack", RawAnimation.begin().thenPlay("normal_attack"))
				.triggerableAnim("bullet_attack", RawAnimation.begin().thenPlay("bullet_attack"))
				.triggerableAnim("self_destruct_charge", RawAnimation.begin().thenLoop("self_destruct_charge"))
				.triggerableAnim("self_destruct_explode", RawAnimation.begin().thenPlay("self_destruct_explode"))
				.triggerableAnim("self_destruct_interrupted", RawAnimation.begin().thenPlay("self_destruct_interrupted"))
				.build());
	}

	@Override
	public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}
}
