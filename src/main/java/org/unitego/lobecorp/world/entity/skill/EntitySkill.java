package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.entity.skill.LcEntitySkillGroups;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/// 由 [Properties] 集中提供基础配置的实体技能基类。
/// 构造后基础配置不可变，具体技能只需实现生命周期回调和额外业务条件。
public abstract class EntitySkill<T extends LivingEntity> implements ISkillAction<T> {

	/// 使用完整的基础属性创建技能。
	///
	/// @param properties 注册技能时构建的属性对象；调用方应至少设置唯一标识
	public EntitySkill(Properties properties) {
	}

	/// 实体技能的链式基础属性配置。
	/// 每次注册应创建独立实例；构造出的 [EntitySkill] 会复制配置值，后续不再读取本对象。
	public static class Properties {
		private Identifier id;
		private @Nullable String descriptionKey;
		private int windupTicks;
		private int durationTicks;
		private int recoveryTicks;
		private int cooldownTicks;
		private boolean locksNavigation;
		private boolean locksMovement;
		private Supplier<EntitySkillGroup> group;
		private boolean mutuallyExclusive = true;
		private boolean overridable = true;
		private boolean interruptsSkills = true;
		private Set<EntitySkillRuntime.SkillState> interruptibleBySkillsDuring = Set.of();
		private ToIntFunction<EntitySkillRuntime<?>> completionCooldown;
		private int cancellationCooldown = -1;
		private List<SkillEffectEntry> effects = List.of();
		private int sequenceCooldown;

		public <T extends LivingEntity> ConfiguredSkill<T> wrap(EntitySkill<T> action) {
			return new ConfiguredSkill<>(action, new SkillSettings(id,
					new SkillParameters(windupTicks, durationTicks, recoveryTicks, cooldownTicks),
					group == null ? LcEntitySkillGroups.CURRENT : group,
					mutuallyExclusive, overridable, interruptsSkills, locksNavigation, locksMovement,
					interruptibleBySkillsDuring, completionCooldown, cancellationCooldown, effects, sequenceCooldown,
					descriptionKey));
		}

		public Properties description(String translationKey) {
			descriptionKey = translationKey;
			return this;
		}

		public Properties sequenceCooldown(int ticks) {
			sequenceCooldown = ticks;
			return this;
		}

		public Properties effects(SkillEffectEntry... entries) {
			effects = List.of(entries);
			return this;
		}

		public Properties completionCooldown(ToIntFunction<EntitySkillRuntime<?>> rule) {
			completionCooldown = rule;
			return this;
		}

		public Properties cancellationCooldown(int ticks) {
			cancellationCooldown = ticks;
			return this;
		}

		/// 设置技能唯一注册标识。
		///
		/// @param id 注册器分配的技能标识
		/// @return 当前属性对象
		public Properties id(Identifier id) {
			this.id = id;
			return this;
		}

		/// 设置技能进入持续阶段前的准备时长。
		///
		/// @param windupTicks 前摇 tick 数
		/// @return 当前属性对象
		public Properties windupTicks(int windupTicks) {
			this.windupTicks = windupTicks;
			return this;
		}

		/// 设置技能持续阶段时长。
		///
		/// @param durationTicks 持续 tick 数；`-1` 表示无限持续
		/// @return 当前属性对象
		public Properties durationTicks(int durationTicks) {
			this.durationTicks = durationTicks;
			return this;
		}

		/// 设置技能效果结束后的收招时长。
		///
		/// @param recoveryTicks 后摇 tick 数
		/// @return 当前属性对象
		public Properties recoveryTicks(int recoveryTicks) {
			this.recoveryTicks = recoveryTicks;
			return this;
		}

		/// 设置技能成功开始施放时写入的默认冷却时长，与前摇、持续和后摇同时计时。
		/// 完成或取消不会重新开始默认冷却；运行实例可以显式覆盖完成或取消时的冷却。
		///
		/// @param cooldownTicks 冷却 tick 数
		/// @return 当前属性对象
		public Properties cooldownTicks(int cooldownTicks) {
			this.cooldownTicks = cooldownTicks;
			return this;
		}

		/// 配置技能在全部运行阶段持续停止 `Mob` 导航。
		///
		/// @return 当前属性对象
		public Properties locksNavigation() {
			this.locksNavigation = true;
			return this;
		}

		/// 配置技能在全部运行阶段清除实体水平位移，同时保留垂直位移。
		///
		/// @return 当前属性对象
		public Properties locksMovement() {
			this.locksMovement = true;
			return this;
		}

		/// 设置技能运行分组，覆盖默认的当前执行组。
		///
		/// @param group 已注册的技能组
		/// @return 当前属性对象
		public Properties group(EntitySkillGroup group) {
			this.group = () -> group;
			return this;
		}

		public Properties group(Supplier<EntitySkillGroup> group) {
			this.group = group;
			return this;
		}

		/// 关闭默认的同技能互斥，使同一实体可以同时持有该技能的多个运行实例。
		/// 分组上限仍然会限制最终可同时运行的数量。
		///
		/// @return 当前属性对象
		public Properties allowsConcurrentInstances() {
			this.mutuallyExclusive = false;
			return this;
		}

		/// 禁止该技能的运行实例在分组满载时被新技能覆盖。
		/// 主动取消、强制取消和实体临时状态清理不受此配置影响。
		///
		/// @return 当前属性对象
		public Properties cannotBeOverridden() {
			this.overridable = false;
			return this;
		}

		/// 配置本技能是否能通过常规施放打断其他技能，默认具备该能力。
		public Properties interruptsSkills(boolean interruptsSkills) {
			this.interruptsSkills = interruptsSkills;
			return this;
		}

		/// 配置允许被其他技能打断的运行阶段，默认没有任何阶段允许。
		public Properties interruptibleBySkillsDuring(EntitySkillRuntime.SkillState... states) {
			this.interruptibleBySkillsDuring = Set.of(states);
			return this;
		}
	}
}
