package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.LcCapabilities;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;

import java.util.List;
import java.util.Map;
import java.util.Set;

/// 实体技能能力的操作边界。
///
/// 能力对象只代理当前实体，不持有技能附件的第二份数据；每次调用都应从实体重新查询能力。
@SuppressWarnings("unused")
public interface IEntitySkillAccess {
	/// 从实体获取能力；普通查看对象可能没有该能力。
	@Nullable
	static IEntitySkillAccess get(LivingEntity entity) {
		return entity.getCapability(LcCapabilities.ENTITY_SKILL);
	}

	/// 便捷入口：以无目标请求检查施放资格，语义见 [#canCast(EntitySkillCastRequest)]。
	static <T extends LivingEntity> boolean canCast(T entity, IEntitySkill<T> skill) {
		return EntitySkillUtil.require(entity).canCast(EntitySkillCastRequest.of(skill));
	}

	/// @return 当前能力所属实体
	LivingEntity entity();

	/// 判断实体当前是否拥有并支持指定技能。
	boolean supports(IEntitySkill<?> skill);

	/// 只检查当前运行阶段、同技能互斥和运行组容量；不检查目标、冷却或技能业务条件。
	default boolean canBeginCast(IEntitySkill<?> skill) {
		return supports(skill) && EntitySkillUtil.canBeginCast(entity(), skill);
	}

	/// @return 默认定义与实体修正合并后的不可变技能视图
	Set<IEntitySkill<?>> skills();

	/// 初始化实体技能附件。只在实体确实需要技能时调用。
	void initialize();

	/// @return 当前运行实例附件的不可变快照
	List<EntitySkillRuntime<?>> activeSkills();

	default boolean control(long runtimeId, net.minecraft.resources.Identifier action) {
		for (var runtime : activeSkills()) {
			if (runtime.id() == runtimeId) {
				return runtime.control(action);
			}
		}
		return false;
	}

	/// 添加或移除实体拥有的技能。
	void addSkill(IEntitySkill<?> skill);

	void removeSkill(IEntitySkill<?> skill);

	/// @return 当前技能组及其并发上限
	Map<EntitySkillGroup, Integer> groups();

	/// @return 不创建默认组的技能组快照
	Map<EntitySkillGroup, Integer> groupsIfPresent();

	void addGroup(EntitySkillGroup group);

	boolean removeGroup(EntitySkillGroup group);

	void setGroupMaximum(EntitySkillGroup group, int maximum);

	void setGroupMaximums(int maximum, EntitySkillGroup... groups);

	boolean isOnCooldown(IEntitySkill<?> skill);

	Map<Identifier, Long> cooldowns();

	/// 检查一次施放请求是否满足施放资格；不注册运行实例，不取消可覆盖技能，也不启动冷却或事件。
	///
	/// 查询会确保技能附件已初始化，并按冷却速度推进既有冷却（可能同步变化）。实现当前不把请求中的
	/// 实体目标或坐标目标传入候选运行实例，[IEntitySkill#canUse] 因而在无目标状态下评估；
	/// 这与 [EntitySkillUtil#cast] 使用的带目标实例存在差异。
	boolean canCast(EntitySkillCastRequest<?> request);

	/// 提交一次技能施放请求。
	EntitySkillCastResult<?> cast(EntitySkillCastRequest<?> request);

	/// 便于实体目标或位置目标调用的请求包装。
	@SuppressWarnings({"rawtypes", "unchecked"})
	default EntitySkillCastResult<?> cast(IEntitySkill<?> skill, Entity target, Vec3 targetPosition) {
		return cast(new EntitySkillCastRequest(skill, target, targetPosition));
	}

	/// 推进当前实体的技能状态机。
	void tick();

	/// 停止并清理当前实体的运行技能。
	void cancelAll(boolean forced);

	/// @return 指定技能当前剩余冷却 tick
	int cooldownTicks(IEntitySkill<?> skill);

	void endSkill();

	void endSkill(IEntitySkill<?> skill);

	void endSkills(IEntitySkill<?>... skills);

	void cancelSkill();

	void cancelSkill(IEntitySkill<?> skill);

	void forceCancelSkill();

	void forceCancelSkill(IEntitySkill<?> skill);

	void cancelSkills(IEntitySkill<?>... skills);

	void forceCancelSkills(IEntitySkill<?>... skills);

	boolean isCasting(IEntitySkill<?> skill);

	boolean isActive(IEntitySkill<?> skill);

	boolean hasActiveSkills();

	boolean isMovementLocked();

	boolean hasActiveSkill(TagKey<IEntitySkill<?>> tag);

	void setCooldown(IEntitySkill<?> skill, int ticks);

	void setCooldowns(int ticks, IEntitySkill<?>... skills);

	int attackCombo();

	void setAttackCombo(int combo);

	/// 获取属于本实体、指定多段技能的非持久化续段状态。
	default MultiStageSkill.Sequence multiStageSequence(MultiStageSkill<?> skill) {
		return EntitySkillUtil.multiStageSequence(entity(), skill);
	}

	void clearTemporaryState();

	void clearRuntimeState();

}
