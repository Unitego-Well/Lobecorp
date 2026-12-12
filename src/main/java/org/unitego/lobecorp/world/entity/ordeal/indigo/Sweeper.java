package org.unitego.lobecorp.world.entity.ordeal.indigo;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.keyframehandler.AutoPlayingSoundKeyframeHandler;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.*;
import org.unitego.lobecorp.conductor.control.ConductorWork;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.LcEntityDataSerializers;
import org.unitego.lobecorp.registry.world.entity.skill.SweeperSkills;
import org.unitego.lobecorp.util.animation.LcAnimationControllerUtil;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.IEntityTarget;
import org.unitego.lobecorp.world.entity.combat.CombatPolicy;
import org.unitego.lobecorp.world.entity.combat.ICombatant;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillAccess;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillHolder;
import org.unitego.lobecorp.world.entity.state.EntityState;
import org.unitego.lobecorp.world.entity.state.IEntityStateHolder;
import org.unitego.lobecorp.world.horde.HordeParticipant;

import java.util.List;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;

/// 清道夫
public class Sweeper extends PathfinderMob implements Enemy, GeoEntity, ILcCustomAnimatable, IIndigoOrdeal,
		IEntityTarget, IEntityStateHolder, IEntitySkillHolder, ICombatant {
	/// 普通攻击临时伤害倍率属性的唯一标识
	public static final Identifier ATTACK_MULTIPLIER = Lobecorp.id("attack_multiplier");

	// 攻击属性标识
	/// 同步清道夫外观变种的数据字段
	private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(Sweeper.class, EntityDataSerializers.INT);

	// 同步数据与存档字段
	/// 同步清道夫当前生物质的数据字段
	private static final EntityDataAccessor<Float> DATA_BIOMASS = SynchedEntityData.defineId(Sweeper.class, EntityDataSerializers.FLOAT);
	/// 同步清道夫当前实体状态的数据字段
	private static final EntityDataAccessor<List<EntityState>> DATA_ENTITY_STATES =
			SynchedEntityData.defineId(Sweeper.class, LcEntityDataSerializers.ENTITY_STATES.get());
	/// 生物质存档字段名称
	private static final String BIOMASS_SAVE_KEY = "Biomass";
	/// 生物质上限相对最大生命值的倍率
	private static final float BIOMASS_CAPACITY_MULTIPLIER = 1.0F;

	// 生物质数值参数
	/// 治疗溢出转换为生物质的比例分母
	private static final float OVERHEAL_TO_BIOMASS_DIVISOR = 5.0F;
	/// 每秒使用生物质恢复的最大生命比例
	private static final float BIOMASS_HEAL_MAX_HEALTH_RATIO_PER_SECOND = 0.05F;
	/// 脱离战斗后开始使用生物质回血的延迟 tick
	private static final int BIOMASS_HEAL_COMBAT_DELAY_TICKS = 2 * TICKS_PER_SECOND;
	private final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);
	private final LcMovementAnimationController movement = new LcMovementAnimationController();
	private final SweeperAi ai = SweeperAi.create(this);
	private long lastCombatGameTime;
	private @Nullable HitboxEffectContext meleeContact;
	@Nullable
	private Entity entityTarget;

	public Sweeper(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
		setPathfindingMalus(PathType.LAVA, -1);
		setPathfindingMalus(PathType.FIRE, -1);
		setPathfindingMalus(PathType.WATER, 10.0F);
		setPathfindingMalus(PathType.WATER_BORDER, 5.0F);
		EntitySkillUtil.initialize(this);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 25.0F)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.ARMOR_TOUGHNESS, 2.0)
				.add(Attributes.ATTACK_DAMAGE, 6.0)
				.add(LcAttributes.ENTITY_SKILL_COOLDOWN_MULTIPLIER, 1.0)
				.add(LcAttributes.DAMAGE_TAKEN_MULTIPLIER)
				.add(Attributes.MOVEMENT_SPEED, 0.23)
				.add(Attributes.ATTACK_KNOCKBACK, 1.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected void playStepSound(BlockPos position, BlockState state) {
		if (level() instanceof ServerLevel level && !isSilent()) {
			CombatPresentationPayload.send(level, Kind.SWEEPER_STEP, position());
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_VARIANT, 0);
		builder.define(DATA_BIOMASS, 0.0F);
		builder.define(DATA_ENTITY_STATES, List.of());
	}

	/// 当前变种
	public SweeperVariant getVariant() {
		return SweeperVariant.byStoredId(getEntityData().get(DATA_VARIANT));
	}

	public void setVariant(SweeperVariant variant) {
		getEntityData().set(DATA_VARIANT, variant.wireId());
	}

	/// 生成时随机分配变种
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData) {
		setVariant(SweeperVariant.byStoredId(level.getRandom().nextInt(SweeperVariant.variantCount())));
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setVariant(SweeperVariant.byStoredId(input.read("Variant", Codec.INT).orElse(0)));
		setBiomass(input.read(BIOMASS_SAVE_KEY, Codec.FLOAT).orElse(0.0F));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Variant", Codec.INT, getVariant().wireId());
		output.store(BIOMASS_SAVE_KEY, Codec.FLOAT, getBiomass());
	}

	/// 当前生物质
	public float getBiomass() {
		return Math.min(getEntityData().get(DATA_BIOMASS), getBiomassCapacity());
	}

	public void setBiomass(float biomass) {
		getEntityData().set(DATA_BIOMASS, Mth.clamp(biomass, 0.0F, getBiomassCapacity()));
	}

	/// 当前生物质上限
	public float getBiomassCapacity() {
		return getMaxHealth() * BIOMASS_CAPACITY_MULTIPLIER;
	}

	/// 攻击连击计数
	public int getAttackCombo() {
		return EntitySkillUtil.getAttackCombo(this);
	}

	public void setAttackCombo(int combo) {
		EntitySkillUtil.setAttackCombo(this, combo);
	}

	@Override
	protected void tickHeadTurn(float yBodyRotT) {
		if (EntitySkillUtil.isCasting(this, SweeperSkills.LEAP.get())) {
			EntityFacingUtil.turn(this, getYRot());
			return;
		}

		super.tickHeadTurn(yBodyRotT);
	}

	/// 飞扑持续阶段不接受移动加速度，沿起跳时锁定的弹道继续运动。
	@Override
	public void travel(@NonNull Vec3 input) {
		var skills = IEntitySkillAccess.get(this);
		super.travel(skills != null && skills.isActive(SweeperSkills.LEAP.get()) ? Vec3.ZERO : input);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		restoreHealthFromBiomass();
		ProfilerFiller profiler = Profiler.get();
		profiler.push("sweeperBrain");
		if (!ConductorWork.active(this)) {
			getBrain().tick(level, this);
		}
		profiler.pop();
		profiler.push("sweeperActivityUpdate");
		if (!ConductorWork.active(this)) {
			ai.updateActivity();
		}
		profiler.pop();
		super.customServerAiStep(level);
	}

	@Override
	public void heal(float amount) {
		if (amount <= 0.0F || isDeadOrDying()) {
			super.heal(amount);
			return;
		}

		float healthBeforeHealing = getHealth();
		super.heal(amount);
		float restoredHealth = getHealth() - healthBeforeHealing;
		float overflowHealing = Math.max(0.0F, amount - restoredHealth);
		if (overflowHealing > 0.0F) {
			setBiomass(getBiomass() + overflowHealing / OVERHEAL_TO_BIOMASS_DIVISOR);
		}
	}

	/// 使用生物质抵消已经完成常规减伤计算的伤害，并返回剩余伤害。
	public float absorbDamageWithBiomass(float damage) {
		float absorbedDamage = Math.min(damage, getBiomass());
		setBiomass(getBiomass() - absorbedDamage);
		return damage - absorbedDamage;
	}

	public void markCombat() {
		lastCombatGameTime = level().getGameTime();
	}

	private void restoreHealthFromBiomass() {
		if (getHealth() >= getMaxHealth() || getBiomass() <= 0.0F
				|| level().getGameTime() - lastCombatGameTime < BIOMASS_HEAL_COMBAT_DELAY_TICKS) {
			return;
		}

		float restoredHealth = Math.min(Math.min(getMaxHealth() - getHealth(), getBiomass()),
				getMaxHealth() * BIOMASS_HEAL_MAX_HEALTH_RATIO_PER_SECOND / TICKS_PER_SECOND);
		setHealth(getHealth() + restoredHealth);
		setBiomass(getBiomass() - restoredHealth);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker) {
			trySetAttackTargetFromDamage(attacker);
		}

		return hurt;
	}

	@Override
	public void die(DamageSource damageSource) {
		setBiomass(0.0F);
		super.die(damageSource);
	}

	/// 尝试把造成伤害的有效实体设为攻击目标；完全由生物质吸收的伤害也可调用。
	public void trySetAttackTargetFromDamage(LivingEntity attacker) {
		CombatUtil.recordAttack(this, attacker);
		if (HordeParticipant.isEvent(this)) {
			return;
		}
		if (!isValidTarget(attacker) || !ai.onHurt()) {
			return;
		}

		getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, attacker);
		getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!(target instanceof LivingEntity livingEntityTarget)) {
			return super.doHurtTarget(level, target);
		}

		float health = livingEntityTarget.getHealth();
		if (!super.doHurtTarget(level, livingEntityTarget)) {
			return false;
		}

		markCombat();

		float inflictedDamage = health - livingEntityTarget.getHealth();
		if (inflictedDamage > 0) {
			heal(inflictedDamage);
		}

		return true;
	}

	public boolean doHurtTarget(ServerLevel level, LivingEntity target, AttributeModifier modifier) {
		AttributeInstance attribute = getAttribute(Attributes.ATTACK_DAMAGE);
		if (attribute != null) {
			attribute.addOrUpdateTransientModifier(modifier);
		}

		try {
			return doHurtTarget(level, target);
		} finally {
			if (attribute != null) {
				attribute.removeModifier(ATTACK_MULTIPLIER);
			}
		}
	}

	public boolean doHurtTarget(ServerLevel level, LivingEntity target, float multiplier) {
		return doHurtTarget(level, target, new AttributeModifier(ATTACK_MULTIPLIER, multiplier, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}

	public boolean doHurtTarget(ServerLevel level, LivingEntity target, float multiplier, @Nullable HitboxEffectContext contact) {
		var previous = meleeContact;
		meleeContact = contact;
		try {
			return doHurtTarget(level, target, multiplier);
		} finally {
			meleeContact = previous;
		}
	}

	public DamageSource consumeMeleeContact(Entity target, DamageSource source) {
		var contact = meleeContact;
		if (contact == null || contact.target() != target || source.getEntity() != this) {
			return source;
		}

		meleeContact = null;
		return contact.damageSource(source);
	}

	public void updateMovementSpeed() {
		ai.updateMovementSpeed();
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
		return (!HordeParticipant.isEvent(this) || !HordeParticipant.get(this).fading()
				&& HordeParticipant.get(this).targetId().equals(entity.getUUID().toString()))
				&& CombatUtil.wantsTarget(this, entity);
	}

	@Override
	public boolean isPickable() {
		return (!HordeParticipant.isEvent(this) || !HordeParticipant.get(this).fading()) && super.isPickable();
	}

	protected SweeperAi ai() {
		return ai;
	}

	@Override
	public List<EntityState> getEntityStates() {
		return getEntityData().get(DATA_ENTITY_STATES);
	}

	@Override
	public void setEntityStates(List<EntityState> states) {
		getEntityData().set(DATA_ENTITY_STATES, List.copyOf(states), true);
	}

	@Override
	public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
		controllers.add(LcAnimationControllerUtil.withDistanceLod(LcAnimationControllerUtil.withoutInitialFadeIn(new LcAnimationControllerBuilder<Sweeper>("locomotion", 2, state -> {
			movement.update(this, state.renderState().getPartialTick());
			if (!movement.moving()) {
				state.setControllerSpeed(1);
				return state.setAndContinue(SweeperAnim.IDLE.getAnimation());
			}

			double runThreshold = getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 1.5;
			if (getDeltaMovement().lengthSqr() > runThreshold * runThreshold) {
				state.setControllerSpeed(0.5f + (float) movement.speed());
				return state.setAndContinue(SweeperAnim.RUN.getAnimation());
			}

			float speed = (float) (getAttributeBaseValue(Attributes.MOVEMENT_SPEED) + movement.speed());
			state.setControllerSpeed(0.5f + speed);
			return state.setAndContinue(SweeperAnim.MOVE.getAnimation());
		})
				.movement(LcMovementAnimationController.TRANSITION_TICKS, SweeperAnim.IDLE.getAnimation(),
						SweeperAnim.MOVE.getAnimation(), SweeperAnim.RUN.getAnimation())
				.blendType(LcControllerBlendType.ADDITIVE)
				.shortestRotationTransitions()
				.build())));
		controllers.add(LcAnimationControllerUtil.withDistanceLod(new LcAnimationControllerBuilder<Sweeper>("action", 2, _ -> PlayState.STOP)
				.blendType(LcControllerBlendType.OVERRIDE)
				.shortestRotationTransitions()
				.triggerableAnim(SweeperAnim.ATTACK1.name(), SweeperAnim.ATTACK1.getAnimation())
				.triggerableAnim(SweeperAnim.ATTACK2.name(), SweeperAnim.ATTACK2.getAnimation())
				.triggerableAnim(SweeperAnim.ATTACK3.name(), SweeperAnim.ATTACK3.getAnimation())
				.triggerableAnim(SweeperAnim.LEAP.name(), SweeperAnim.LEAP.getAnimation())
				.triggerableAnim(SweeperAnim.LEAP_FLIGHT.name(), SweeperAnim.LEAP_FLIGHT.getAnimation())
				.triggerableAnim(SweeperAnim.LEAP2.name(), SweeperAnim.LEAP2.getAnimation())
				.triggerableAnim(SweeperAnim.CLEAR1.name(), SweeperAnim.CLEAR1.getAnimation())
				.triggerableAnim(SweeperAnim.CLEAR2.name(), SweeperAnim.CLEAR2.getAnimation())
				.triggerableAnim(SweeperAnim.CLEAR3.name(), SweeperAnim.CLEAR3.getAnimation())
				.build().setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler<>())));
	}

	public void playActionAnimation(SweeperAnim animation) {
		if (level().isClientSide()) {
			var controller = getAnimatableInstanceCache().getManagerForId(getId())
					.getAnimationControllers().get("action");
			if (controller != null) {
				LcAnimationControllerTransitions.of(controller).lobecorp$setAnimationTransitionMode(
						animation == SweeperAnim.CLEAR1 || animation == SweeperAnim.CLEAR2 || animation == SweeperAnim.CLEAR3
								|| animation == SweeperAnim.LEAP || animation == SweeperAnim.LEAP_FLIGHT || animation == SweeperAnim.LEAP2
								? LcTransitionMode.OVERLAP : LcTransitionMode.SEQUENTIAL);
			}

			playCustomAnimation("action", animation.name());
		}
	}

	public void stopActionAnimation() {
		if (level().isClientSide()) {
			stopCustomAnimation("action", null);
		}
	}

	@Override
	public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
		return animatableInstanceCache;
	}

	@Override
	@Nullable
	public Entity getEntityTarget() {
		return entityTarget;
	}

	@Override
	public void setEntityTarget(@Nullable Entity entity) {
		entityTarget = entity;
	}

	@Override
	protected Brain<Sweeper> makeBrain(Brain.Packed packedBrain) {
		return SweeperAi.makeBrain(this, packedBrain);
	}

	@Override
	public Brain<Sweeper> getBrain() {
		return (Brain<Sweeper>) super.getBrain();
	}
}
