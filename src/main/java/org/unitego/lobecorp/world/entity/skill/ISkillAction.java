package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.entity.skill.SkillControls;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;

public interface ISkillAction<T extends LivingEntity> {
	/// 阶段时长的时间倍率，大于 1 表示更快（例如攻速提升）。默认不缩放，技能可单独覆盖；冷却不受影响。
	default double timeScale(T owner, EntitySkillRuntime<T> runtime) {
		return 1.0;
	}

	default boolean isBasicAttack() {
		return false;
	}

	/// 普通武器后摇允许移动和后续操作结束；软后摇继续占用技能组。
	default boolean ordinaryWeaponRecovery(EntitySkillRuntime<?> runtime) {
		return true;
	}

	default boolean usesMeleeControls() {
		return false;
	}

	default boolean slowsMeleeMovement(EntitySkillRuntime<?> runtime) {
		return true;
	}

	default boolean allowsMeleeApproach() {
		return true;
	}

	/// 近战外也可声明固定头部的表现，不接管相机。
	default boolean locksAttackHead() {
		return false;
	}

	default boolean finishRecoveryOnMovement() {
		return false;
	}

	default boolean onControl(T owner, EntitySkillRuntime<T> runtime, Identifier action) {
		if (action.equals(SkillControls.END) && runtime.state() == EntitySkillRuntime.SkillState.ACTIVE) {
			EntitySkillUtil.endRuntime(runtime);
			return true;
		}
		if (action.equals(SkillControls.CANCEL)) {
			EntitySkillUtil.cancelRuntime(owner, runtime, false);
			return !EntitySkillUtil.getActiveSkills(owner).contains(runtime);
		}
		return false;
	}

	default boolean canUse(T owner, EntitySkillRuntime<T> runtime) {
		return true;
	}

	default boolean prepareAim(T owner, EntitySkillRuntime<T> runtime) {
		return true;
	}

	default boolean canBeCancelled(T owner, EntitySkillRuntime<T> runtime) {
		return runtime.state() != EntitySkillRuntime.SkillState.WINDUP || canInterruptDuringWindup(owner, runtime);
	}

	default boolean canBeOverridden(T owner, EntitySkillRuntime<T> runtime, IEntitySkill<?> replacement) {
		return true;
	}

	default boolean isInterruptibleBySkill(T owner, EntitySkillRuntime<T> runtime) {
		return false;
	}

	default boolean canInterruptDuringWindup(T owner, EntitySkillRuntime<T> runtime) {
		return interruptibleDuringWindup();
	}

	default boolean interruptibleDuringWindup() {
		return true;
	}

	default void onWindupStart(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onWindupTick(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onActivate(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onTick(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onEnd(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onRecoveryEnd(T owner, EntitySkillRuntime<T> runtime) {
	}

	default void onCancel(T owner, EntitySkillRuntime<T> runtime) {
	}

	default CompoundTag snapshot(EntitySkillRuntime<?> runtime) {
		return new CompoundTag();
	}

	default void restore(EntitySkillRuntime<?> runtime, CompoundTag state) {
	}
}
