package org.unitego.lobecorp.world.entity;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.registry.translation.EntityTranslationKeys;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.horde.HordeCleanupUtil;
import org.unitego.lobecorp.world.entity.state.IEntityStateHolder;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRuntime;

import java.util.List;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;

/// 保存并展示原实体快照的尸体实体，负责腐烂移除与尺寸缓存。
public class EntityCorpse<T extends Entity> extends LivingEntity implements IEntityWithComplexSpawn {
	/// 尸体显示名称翻译键。
	/// 尸体自动腐烂前的最大存续 tick。
	public static final int MAX_ROT_REMOVED_TICK = 120 * TICKS_PER_SECOND;
	/// 无原实体缓存时重新检查尸体有效性的间隔，单位为 tick。
	private static final int OWNER_RECHECK_INTERVAL_TICKS = TICKS_PER_SECOND;
	/// 尸体死亡流程使用的移除计时，单位为 tick。
	private static final int DEATH_REMOVAL_DELAY_TICKS = TICKS_PER_SECOND;
	/// 尸体在水中追加浮力的垂直速度阈值。
	private static final float WATER_FALL_SPEED_THRESHOLD = 0.06F;
	/// 尸体在水中每 tick 追加的浮力速度。
	private static final double WATER_BUOYANCY = 0.015;
	/// 尸体在水中的水平速度保留倍率。
	private static final double WATER_HORIZONTAL_DAMPING = 0.99;
	/// 尸体在水中允许的最大向上速度。
	private static final double MAXIMUM_WATER_VERTICAL_SPEED = 0.1;
	/// 尸体在岩浆中每 tick 追加的浮力速度。
	private static final double LAVA_BUOYANCY = 0.015;
	/// 尸体在岩浆中的水平速度保留倍率。
	private static final double LAVA_HORIZONTAL_DAMPING = 0.95;
	private static final Logger LOGGER = LogUtils.getLogger();
	private CompoundTag ownerEntityTag = new CompoundTag();
	private @Nullable CorpseAppearance appearance;
	/// 原实体或用于客户端渲染的代理。
	@Nullable
	private T ownerEntity;
	/// 事件相关尸体的绝对世界期限，-1表示沿用普通腐烂规则。
	private long eventCleanupAt = -1;
	private long visualRevision;
	@Nullable
	private EntityDimensions cachedDimensions;

	public EntityCorpse(EntityType<? extends EntityCorpse<?>> type, Level level) {
		super(type, level);
		reset();
	}

	public static <T extends Entity> EntityCorpse<T> createCorpse(T entity) {
		EntityCorpse<T> entityCorpse = new EntityCorpse<>(LcEntityTypes.ENTITY_CORPSE.get(), entity.level());
		if (HordeParticipant.isEvent(entity)) {
			HordeParticipant.set(entityCorpse, HordeParticipant.get(entity));
		}
		if (HordeCleanupUtil.hasTimedCorpse(entity)) {
			entityCorpse.eventCleanupAt = entity.level().getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS;
		}
		clearTemporaryState(entity);
		entityCorpse.setOwnerEntityTag(entityCorpse.getEntityCompoundTag(entity));
		entityCorpse.appearance = CorpseAppearance.capture(entity);
		entityCorpse.absSnapTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
		return entityCorpse;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createLivingAttributes()
				.add(LcAttributes.DAMAGE_TAKEN_MULTIPLIER);
	}

	private static void clearTemporaryState(@Nullable Entity entity) {
		if (entity == null) {
			return;
		}

		entity.setDeltaMovement(Vec3.ZERO);
		entity.fallDistance = 0.0F;
		entity.clearFire();
		entity.setAirSupply(entity.getMaxAirSupply());
		entity.setTicksFrozen(0);
		if (!(entity instanceof LivingEntity livingEntity)) {
			return;
		}

		livingEntity.removeAllEffects();
		for (AttributeInstance.Packed packedAttribute : livingEntity.getAttributes().pack()) {
			AttributeInstance attribute = livingEntity.getAttribute(packedAttribute.attribute());
			if (attribute == null) {
				continue;
			}

			for (AttributeModifier modifier : attribute.getModifiers()) {
				if (!attribute.getPermanentModifiers().contains(modifier)) {
					attribute.removeModifier(modifier);
				}
			}
		}

		if (entity instanceof IEntityStateHolder stateHolder) {
			stateHolder.setEntityStates(List.of());
		}

		if (!(entity instanceof Mob mob)) {
			return;
		}

		Brain<?> brain = mob.getBrain();
		brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		brain.eraseMemory(MemoryModuleType.PATH);
		brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
		brain.eraseMemory(MemoryModuleType.HURT_BY);
		brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
		EntitySkillUtil.clearTemporaryState(livingEntity);
		mob.setTarget(null);
		mob.getNavigation().stop();
	}

	public double renderDistance() {
		return isComplexModel() || hasCorpseAnimation() ? 32 : 180;
	}

	public boolean hasCorpseAnimation() {
		return false;
	}

	public boolean isComplexModel() {
		return false;
	}

	public long visualRevision() {
		return visualRevision;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		double range = renderDistance();
		return range > 0 && distance < range * range;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		eventCleanupAt = input.getLongOr("HordeCleanupAt", -1);
		CompoundTag compoundTag = input.read("OwnerEntity", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		setOwnerEntityTag(compoundTag);
		if (ownerEntity != null) {
			appearance = CorpseAppearance.capture(ownerEntity);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("OwnerEntity", CompoundTag.CODEC, getOwnerEntityTag());
		output.putLong("HordeCleanupAt", eventCleanupAt);
	}

	public long eventCleanupAt() {
		return eventCleanupAt;
	}

	@Override
	public void tick() {
		boolean resting = level() instanceof ServerLevel && ModContributions.active().restingRemains(this);
		if (!resting) {
			super.tick();
		}

		if (eventCleanupAt < 0 && !level().isClientSide() && HordeParticipant.isEvent(this)) {
			eventCleanupAt = level().getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS;
		}

		if (eventCleanupAt >= 0 && level() instanceof ServerLevel level
				&& level.getGameTime() >= eventCleanupAt
				&& !HordeRuntime.protectedFromCleanup(level, getBoundingBox())) {
			discard();
			return;
		}

		if (!level().isClientSide() && tickCount >= MAX_ROT_REMOVED_TICK) {
			remove(RemovalReason.DISCARDED);
			return;
		}

		if (!level().isClientSide() && tickCount % OWNER_RECHECK_INTERVAL_TICKS == 0 && ownerEntity == null) {
			remove(RemovalReason.DISCARDED);
			return;
		}

		if (resting) return;
		if (this.isInWater()) {
			this.setUnderwaterMovement();
		} else if (this.isInLava()) {
			this.setUnderLavaMovement();
		} else {
			this.applyGravity();
		}
	}

	private void setUnderwaterMovement() {
		Vec3 movement = this.getDeltaMovement();
		double newY = movement.y + (movement.y < WATER_FALL_SPEED_THRESHOLD ? WATER_BUOYANCY : 0.0);
		this.setDeltaMovement(movement.x * WATER_HORIZONTAL_DAMPING, Math.min(newY, MAXIMUM_WATER_VERTICAL_SPEED), movement.z * WATER_HORIZONTAL_DAMPING);
	}

	private void setUnderLavaMovement() {
		Vec3 movement = this.getDeltaMovement();
		this.setDeltaMovement(movement.x * LAVA_HORIZONTAL_DAMPING, movement.y + LAVA_BUOYANCY, movement.z * LAVA_HORIZONTAL_DAMPING);
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return true;
		}

		if (source.is(DamageTypes.DROWN)) {
			return true;
		}

		if (source.is(DamageTypes.IN_WALL)) {
			return true;
		}

		if (source.is(DamageTypes.MAGIC)) {
			return true;
		}

		if (source.is(DamageTypes.INDIRECT_MAGIC)) {
			return true;
		}

		if (source.is(DamageTypes.WITHER)) {
			return true;
		}

		if (source.is(DamageTypes.WITHER_SKULL)) {
			return true;
		}

		if (source.is(DamageTypes.HOT_FLOOR)) {
			return true;
		}

		if (source.is(DamageTypes.CACTUS)) {
			return true;
		}

		return super.isInvulnerableTo(level, source);
	}

	@Override
	protected double getDefaultGravity() {
		return 0.04;
	}

	@Override
	public void knockback(double strength, double x, double z) {
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean attackable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected boolean canRide(Entity vehicle) {
		return false;
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
		var snapshot = appearance;
		buffer.writeBoolean(snapshot != null);
		if (snapshot != null) {
			snapshot.write(buffer);
		}
	}

	@Override
	@SuppressWarnings("unchecked")
	public void readSpawnData(RegistryFriendlyByteBuf buffer) {
		if (buffer.readBoolean()) {
			updateOwnerEntity((T) CorpseAppearance.read(buffer).create(level(), position(), getYRot(), getXRot()));
		}
	}

	protected void updateOwnerEntity(@Nullable T newOwnerEntity) {
		visualRevision++;
		if (newOwnerEntity == null) {
			reset();
			return;
		}

		this.ownerEntity = newOwnerEntity;
		ownerEntity.setOldPosAndRot();
		if (newOwnerEntity instanceof LivingEntity livingEntity) {
			livingEntity.yBodyRotO = livingEntity.yBodyRot;
			livingEntity.yHeadRotO = livingEntity.yHeadRot;
		}

		if (!level().isClientSide()) {
			float health = (float) (newOwnerEntity instanceof LivingEntity living
					? living.getAttributeValue(Attributes.MAX_HEALTH) : Attributes.MAX_HEALTH.value().getDefaultValue());
			getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
			setHealth(health);
		}

		updateCachedDimensions();
		refreshDimensions();
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		if (cachedDimensions != null) {
			return cachedDimensions;
		}

		return super.getDefaultDimensions(pose);
	}

	protected void updateCachedDimensions() {
		if (ownerEntity == null) {
			cachedDimensions = null;
			return;
		}

		EntityDimensions original = ownerEntity.getDimensions(Pose.STANDING);
		float newHeight = original.width() / 2.0F;
		float newWidth = original.height();
		cachedDimensions = EntityDimensions.fixed(newWidth, newHeight);
	}

	protected @NonNull CompoundTag getEntityCompoundTag(@Nullable T entity) {
		if (entity == null) {
			return new CompoundTag();
		}

		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(entity.problemPath(), LOGGER)) {
			TagValueOutput tagOutput = TagValueOutput.createWithContext(reporter, entity.registryAccess());
			entity.saveWithoutId(tagOutput);
			tagOutput.putString("id", entity.getEncodeId());
			return tagOutput.buildResult();
		}
	}

	protected void reset() {
		ownerEntity = null;
		cachedDimensions = null;
		ownerEntityTag = new CompoundTag();
		appearance = null;
		float health = (float) (Attributes.MAX_HEALTH.value().getDefaultValue());
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		setHealth(health);
		refreshDimensions();
	}

	@Override
	protected void tickDeath() {
		deathTime = DEATH_REMOVAL_DELAY_TICKS;
		super.tickDeath();
	}

	protected CompoundTag getOwnerEntityTag() {
		return ownerEntityTag;
	}

	protected void setOwnerEntityTag(CompoundTag tag) {
		if (level().isClientSide()) {
			return;
		}

		ownerEntityTag = tag;
		updateOwnerEntity(createOwnerEntity(tag));
	}

	@Nullable
	public T getOwnerEntity() {
		return ownerEntity;
	}

	@Nullable
	public T createRevivedOwnerEntity() {
		if (level().isClientSide() || HordeParticipant.isEvent(this)) {
			return null;
		}
		T ownerEntity = createOwnerEntity(getOwnerEntityTag());
		if (ownerEntity == null) {
			return null;
		}

		T revivedEntity = (T) ownerEntity.getType().create(level(), EntitySpawnReason.LOAD);
		if (revivedEntity == null) {
			return null;
		}

		revivedEntity.restoreFrom(ownerEntity);
		clearTemporaryState(revivedEntity);
		return revivedEntity;
	}

	@Nullable
	public T createOwnerEntity(CompoundTag tag) {
		if (tag.isEmpty()) {
			return null;
		}

		try (ProblemReporter.ScopedCollector reporterx = new ProblemReporter.ScopedCollector(this.problemPath(), LOGGER)) {
			Level level = level();
			ValueInput input = TagValueInput.create(reporterx.forChild(() -> ""),
					level.registryAccess(), tag);
			return (T) EntityType.create(input, level, EntitySpawnReason.LOAD).orElse(null);
		}
	}

	@Override
	public Component getDisplayName() {
		if (ownerEntity != null) {
			return Component.translatable(EntityTranslationKeys.ENTITY_LOBECORP_ENTITY_CORPSE_DISPLAY_NAME, ownerEntity.getDisplayName());
		}

		return super.getDisplayName();
	}
}
