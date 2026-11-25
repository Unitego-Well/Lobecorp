package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.tc.EntitySkillSyncPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.skill.LcEntitySkillGroups;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillDebugUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponSkillSource;
import org.unitego.lobecorp.world.entity.state.EntityStateHandle;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.entity.state.EntityStates;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/// 单次技能施放的可变运行状态。
/// 实例由 [IEntitySkillAccess] 能力实现创建并存放在实体的非持久化运行态附件中；
/// 技能实现可以使用目标、计划位移、成功标记和阶段计时保存本次施放数据。
public final class EntitySkillRuntime<T extends LivingEntity> {
	private long id;
	private long inputId;
	private boolean commanded;
	private final EnumSet<EntitySkillSyncPayload.Callback> callbacks =
			EnumSet.noneOf(EntitySkillSyncPayload.Callback.class);
	private final T owner;
	private final IEntitySkill<T> skill;
	private final Map<TypedDataKey<?>, Object> data = new HashMap<>();
	private @Nullable WeaponSkillSource weaponSource;
	private @Nullable EntityStateHandle bodyYawLock;
	private @Nullable EntityStateHandle attackPitchLock;
	private @Nullable EntityStateHandle forcedView;
	private @Nullable EntityStateHandle meleeFacing;
	private SkillState state;
	private int ticksLeft;
	private int activeTicks;
	private int elapsedTicks;
	@Nullable
	private Integer cooldownTicksOverride;
	private boolean successful;
	/// 本次多段技能施放的段数，从 0 开始；与运行实例一起同步。
	private int sequenceStage;
	@Nullable
	private Entity target;
	@Nullable
	private Vec3 targetPosition;
	@Nullable
	private Vec3 plannedMovement;

	/// 创建指定阶段的技能运行实例。
	///
	/// @param owner     本次施放的实体拥有者
	/// @param skill     正在运行的技能定义
	/// @param state     初始生命周期阶段
	/// @param ticksLeft 初始阶段剩余 tick；持续阶段可使用 `-1` 表示无限
	public EntitySkillRuntime(T owner, IEntitySkill<T> skill, SkillState state, int ticksLeft) {
		this(0L, owner, skill, state, ticksLeft);
	}

	/// 创建带有实体内运行实例 ID 的技能运行实例。
	public EntitySkillRuntime(long id, T owner, IEntitySkill<T> skill, SkillState state, int ticksLeft) {
		this.id = id;
		this.owner = owner;
		this.skill = skill;
		this.state = state;
		this.ticksLeft = ticksLeft;
	}

	/// @return 实体内递增的运行实例 ID；临时兼容实例可能返回零
	public long id() {
		return id;
	}

	public long inputId() {
		return inputId;
	}

	public void emit(SkillFact fact) {
		if (skill instanceof ConfiguredSkill<?> configured) {
			EntitySkillUtil.activeRuntimeData(owner).effect(owner.tickCount, () -> configured.emit(this, fact));
		}
	}

	public void setInputId(long value) {
		inputId = value;
	}

	public boolean commanded() {
		return commanded;
	}

	public void setCommanded(boolean commanded) {
		this.commanded = commanded;
	}

	public void confirmId(long value) {
		id = value;
	}

	/// @return 本次技能运行所属的实体
	public T owner() {
		return owner;
	}

	public @Nullable WeaponSkillSource weaponSource() {
		return weaponSource;
	}

	public boolean isOrdinaryWeaponRecovery() {
		return state == SkillState.RECOVERY && weaponSource != null
				&& skill.logic().ordinaryWeaponRecovery(this);
	}

	public boolean usesMeleeControls() {
		return skill.logic().usesMeleeControls() || weaponSource != null && !weaponSource.weapon().attackDefinition().remote();
	}

	public void setWeaponSource(@Nullable WeaponSkillSource source) {
		weaponSource = source;
	}

	/// @return 本次运行使用的技能定义
	public IEntitySkill<T> skill() {
		return skill;
	}

	/// 执行技能定义的额外施放条件检查。
	///
	/// @return [IEntitySkill#canUse] 的检查结果
	public boolean canUse() {
		return skill.canUse(owner, this);
	}

	public boolean control(Identifier action) {
		if (!EntitySkillUtil.activeRuntimeData(owner).acceptRequest(owner.tickCount)) {
			return false;
		}
		boolean handled = skill.onControl(owner, this, action);
		if (handled && !owner.level().isClientSide() && EntitySkillUtil.getActiveSkills(owner).contains(this)) {
			sync(EntitySkillSyncPayload.Callback.SNAPSHOT);
		}
		return handled;
	}

	public void onWindupStart() {
		if (!callbacks.add(EntitySkillSyncPayload.Callback.WINDUP_START)) {
			return;
		}
		if (skill.logic() instanceof MultiStageSkill<?> multiStage) {
			multiStage.beginStage(this);
		}
		if (!owner.level().isClientSide()) {
			boolean lockHead = skill.logic().locksAttackHead();
			if (usesMeleeControls()) {
				if (owner instanceof Player) {
					meleeFacing = EntityStates.push(owner, EntityStateTypes.ALIGN_BODY_TO_HEAD, true);
				}
			} else if (lockHead || owner instanceof Player
					&& (skill.group() == LcEntitySkillGroups.CURRENT.get() || skill.group() == LcEntitySkillGroups.WEAPON.get())) {
				float yaw = owner instanceof Player ? owner.getYRot() : owner.yBodyRot;
				float pitch = owner.getXRot();
				if (owner instanceof Player player && weaponSource != null && inputId > 0) {
					var operation = player.getExistingDataOrNull(LcAttachmentTypes.ITEM_OPERATIONS);
					if (operation != null && operation.processingInput == inputId) {
						if (Float.isFinite(operation.yaw)) {
							yaw = operation.yaw;
						}
						if (Float.isFinite(operation.pitch)) {
							pitch = Mth.clamp(operation.pitch, -90.0F, 90.0F);
						}
					}
				}

				lockFacing(yaw, pitch, lockHead);
			}
		}
		EntitySkillDebugUtil.log(this, "windup-start");
		skill.onWindupStart(owner, this);
		sync(EntitySkillSyncPayload.Callback.WINDUP_START);
	}

	/// 需要强制调整相机的技能调用此入口，服务端立即应用目标角度，客户端平滑跟随。
	public void forceAttackFacing(float yaw, float pitch) {
		if (owner.level().isClientSide()) {
			return;
		}

		lockFacing(yaw, pitch, true);
		owner.setYRot(yaw);
		owner.setXRot(pitch);
		if (forcedView == null && owner instanceof Player) {
			forcedView = EntityStates.push(owner, EntityStateTypes.FORCE_ATTACK_VIEW, true);
		}
	}

	private void lockFacing(float yaw, float pitch, boolean lockHead) {
		owner.setYBodyRot(yaw);
		if (bodyYawLock == null) {
			bodyYawLock = EntityStates.push(owner, EntityStateTypes.LOCK_BODY_YAW, yaw);
		} else {
			bodyYawLock.update(yaw);
		}

		if (lockHead) {
			owner.setYHeadRot(yaw);
			if (attackPitchLock == null) {
				attackPitchLock = EntityStates.push(owner, EntityStateTypes.LOCK_ATTACK_PITCH, pitch);
			} else {
				attackPitchLock.update(pitch);
			}
		}
	}

	public void onWindupTick() {
		skill.onWindupTick(owner, this);
	}

	public void onActivate() {
		if (!callbacks.add(EntitySkillSyncPayload.Callback.ACTIVATE)) {
			return;
		}
		skill.onActivate(owner, this);
		sync(EntitySkillSyncPayload.Callback.ACTIVATE);
	}

	public void onTick() {
		skill.onTick(owner, this);
	}

	public void onEnd() {
		if (!callbacks.add(EntitySkillSyncPayload.Callback.END)) {
			return;
		}
		EntitySkillDebugUtil.log(this, "effect-end");
		if (!usesMeleeControls() && (attackPitchLock == null || skill.logic().ordinaryWeaponRecovery(this))) {
			releaseAttackControls();
		}
		sync(EntitySkillSyncPayload.Callback.END);
		skill.onEnd(owner, this);
	}

	public void onRecoveryEnd() {
		if (!callbacks.add(EntitySkillSyncPayload.Callback.RECOVERY_END)) {
			return;
		}
		EntitySkillDebugUtil.log(this, "recovery-end");
		releaseAttackControls();
		sync(EntitySkillSyncPayload.Callback.RECOVERY_END);
		skill.onRecoveryEnd(owner, this);
	}

	public int sequenceStage() {
		return sequenceStage;
	}

	public void setSequenceStage(int sequenceStage) {
		this.sequenceStage = sequenceStage;
	}

	public void onCancel() {
		if (!callbacks.add(EntitySkillSyncPayload.Callback.CANCEL)) {
			return;
		}
		EntitySkillDebugUtil.log(this, "cancel");
		releaseAttackControls();
		sync(EntitySkillSyncPayload.Callback.CANCEL);
		skill.onCancel(owner, this);
	}

	private void releaseAttackControls() {
		if (bodyYawLock != null) {
			bodyYawLock.remove();
			bodyYawLock = null;
		}

		if (attackPitchLock != null) {
			attackPitchLock.remove();
			attackPitchLock = null;
		}

		if (forcedView != null) {
			forcedView.remove();
			forcedView = null;
		}

		if (meleeFacing != null) {
			meleeFacing.remove();
			meleeFacing = null;
		}
	}

	private void sync(EntitySkillSyncPayload.Callback callback) {
		if (!owner.level().isClientSide()) {
			EntitySkillSyncPayload.send(this, callback);
		}
	}

	public boolean receivedCallback(EntitySkillSyncPayload.Callback callback) {
		return callbacks.contains(callback);
	}

	public void observeCallback(EntitySkillSyncPayload.Callback callback) {
		callbacks.add(callback);
	}

	/// @return 当前生命周期阶段
	public SkillState state() {
		return state;
	}

	/// 读取本次施放当前阶段的技能打断资格，不影响普通或强制取消。
	public boolean isInterruptibleBySkill() {
		return skill.isInterruptibleBySkill(owner, this);
	}

	/// 更新当前生命周期阶段。通常仅由技能管理器推进状态机时调用。
	///
	/// @param state 新阶段
	public void setState(SkillState state) {
		EntitySkillDebugUtil.log(this, "state-change " + this.state + " -> " + state);
		this.state = state;
	}

	/// 当前阶段剩余 tick。-1 仅用于无限持续的 ACTIVE 阶段
	///
	/// @return 当前阶段剩余 tick
	public int ticksLeft() {
		return ticksLeft;
	}

	/// 设置当前阶段剩余 tick。通常仅由技能管理器或同步处理使用。
	///
	/// @param ticksLeft 新的剩余 tick
	public void setTicksLeft(int ticksLeft) {
		this.ticksLeft = ticksLeft;
	}

	/// 当前技能进入持续阶段后的 tick 数。
	///
	/// @return 已经过的持续阶段 tick 数
	public int activeTicks() {
		return activeTicks;
	}

	/// 将持续阶段计数增加一 tick。
	public void incrementActiveTicks() {
		activeTicks++;
	}

	/// 覆盖持续阶段计数，主要用于同步恢复运行快照。
	///
	/// @param activeTicks 新的持续阶段 tick 数
	public void setActiveTicks(int activeTicks) {
		this.activeTicks = activeTicks;
	}

	/// 当前施放从技能开始起已经进入的 tick 数，包含前摇。
	/// 首次由技能管理器推进时为 1，不会因生命周期阶段切换而重置。
	///
	/// @return 从技能开始计算的绝对 tick
	public int elapsedTicks() {
		return elapsedTicks;
	}

	/// 将技能绝对时间推进一 tick。
	/// 仅由技能管理器在处理本次实体 tick 前调用。
	public void incrementElapsedTicks() {
		elapsedTicks++;
	}

	public void setElapsedTicks(int value) {
		elapsedTicks = value;
	}

	/// 覆盖本次施放结束或取消后写入的冷却时间。
	/// 该值只属于当前运行实例，不持久化也不同步；结束或取消时以当时的游戏时间为基准应用冷却倍率并写入。
	/// 未设置时保留成功开始施放时写入的默认冷却，不在结束或取消时重新计时。
	///
	/// @param cooldownTicks 本次施放的冷却 tick；小于等于零表示不保留冷却
	public void setCooldownTicks(int cooldownTicks) {
		cooldownTicksOverride = cooldownTicks;
	}

	/// @return 本次施放是否显式设置了结束或取消时应用的冷却覆盖值
	public boolean hasCooldownTicksOverride() {
		return cooldownTicksOverride != null;
	}

	/// 返回本次施放的冷却配置值；未显式覆盖时，此方法不会使结束或取消重新开始默认冷却。
	///
	/// @return 运行态覆盖值；未设置时返回技能定义的默认冷却
	public int cooldownTicks() {
		return cooldownTicksOverride == null ? skill.cooldownTicks() : cooldownTicksOverride;
	}

	/// 标记本次技能已经成功产生效果。
	public void markSuccessful() {
		if (!successful) {
			successful = true;
			sync(EntitySkillSyncPayload.Callback.SNAPSHOT);
		}
	}

	/// @return 技能是否已经被标记为成功产生效果
	public boolean isSuccessful() {
		return successful;
	}

	/// 锁定本次施放使用的目标，避免 Sensor 更新时切换目标。
	///
	/// @param target 本次施放目标；`null` 表示清除目标
	public void setTarget(@Nullable Entity target) {
		this.target = target;
	}

	/// @return 当前锁定目标；没有目标时返回 `null`
	@Nullable
	public Entity target() {
		return target;
	}

	/// 按期望类型获取当前目标。
	///
	/// @param targetType 目标实体类型
	/// @return 目标类型匹配时返回目标，否则返回 `null`
	@Nullable
	public <E extends Entity> E target(Class<E> targetType) {
		return targetType.isInstance(target) ? targetType.cast(target) : null;
	}

	/// 锁定本次施放使用的坐标目标。
	public void setTargetPosition(@Nullable Vec3 targetPosition) {
		this.targetPosition = targetPosition;
	}

	/// @return 本次施放使用的坐标目标；未指定时返回 `null`
	@Nullable
	public Vec3 targetPosition() {
		return targetPosition;
	}

	/// 设置技能预先计算的位移向量。
	///
	/// @param plannedMovement 计划位移；`null` 表示清除
	public void setPlannedMovement(@Nullable Vec3 plannedMovement) {
		this.plannedMovement = plannedMovement;
	}

	/// @return 当前计划位移；未设置时返回 `null`
	@Nullable
	public Vec3 plannedMovement() {
		return plannedMovement;
	}

	/// 保存只属于本次施放且不持久化、不同步的类型安全数据。
	///
	/// @param key   数据键
	/// @param value 数据值
	/// @param <V>   数据类型
	public <V> void setData(TypedDataKey<V> key, V value) {
		data.put(key, value);
	}

	/// 读取本次施放的类型安全临时数据。
	///
	/// @param key 数据键
	/// @param <V> 数据类型
	/// @return 已保存的值；未设置时返回 `null`
	@SuppressWarnings("unchecked")
	@Nullable
	public <V> V getData(TypedDataKey<V> key) {
		return (V) data.get(key);
	}

	/// 移除并返回本次施放的类型安全临时数据。
	///
	/// @param key 数据键
	/// @param <V> 数据类型
	/// @return 被移除的值；未设置时返回 `null`
	@SuppressWarnings("unchecked")
	@Nullable
	public <V> V removeData(TypedDataKey<V> key) {
		return (V) data.remove(key);
	}

	/// 检查本次施放是否保存了指定数据键。
	///
	/// @param key 数据键
	/// @return 数据键是否存在
	public boolean hasData(TypedDataKey<?> key) {
		return data.containsKey(key);
	}

	/// 技能状态机阶段
	public enum SkillState {
		/// 前摇：施放准备，效果尚未生效
		WINDUP,
		/// 持续：技能生效中（-1 为无限）
		ACTIVE,
		/// 后摇：效果结束，收招阶段
		RECOVERY
	}
}
