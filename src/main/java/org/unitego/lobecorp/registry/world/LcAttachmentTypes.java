package org.unitego.lobecorp.registry.world;

import org.unitego.lobecorp.world.containment.PortraitBond;
import java.util.Optional;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.conductor.ability.ConductorAbilityState;
import org.unitego.lobecorp.conductor.control.ConductorUnitRuntime;
import org.unitego.lobecorp.conductor.data.ConductorUnitData;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageAttachmentSync;
import org.unitego.lobecorp.particle.text.TextParticleLevelData;
import org.unitego.lobecorp.registry.LcCodecs;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.world.entity.combat.CombatMemory;
import org.unitego.lobecorp.world.entity.control.EntityGrabState;
import org.unitego.lobecorp.world.entity.damage.LcResourceState;
import org.unitego.lobecorp.world.entity.damage.LcShieldState;
import org.unitego.lobecorp.world.entity.damage.ResourceBreakState;
import org.unitego.lobecorp.world.entity.damage.ResourceRecoveryState;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageState;
import org.unitego.lobecorp.world.entity.level.EntityDangerLevelState;
import org.unitego.lobecorp.world.entity.skill.EntitySkillCooldownClock;
import org.unitego.lobecorp.world.entity.skill.EntitySkillGroup;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntimeData;
import org.unitego.lobecorp.world.entity.skill.EntitySkillState;
import org.unitego.lobecorp.world.entity.state.EntityStateAttachment;
import org.unitego.lobecorp.world.hitbox.HitboxLevelData;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.item.equipment.weapon.DailyKillState;
import org.unitego.lobecorp.world.item.equipment.EquipmentSynergyState;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponUseState;
import org.unitego.lobecorp.world.item.operation.ItemOperationState;
import org.unitego.lobecorp.world.item.component.curio.PeriodicHealingComponent;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.Map;
import java.util.function.Supplier;

/// NeoForge 数据附件
public interface LcAttachmentTypes {
	DeferredRegister<AttachmentType<?>> REGISTER =
			DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Lobecorp.NAMESPACE);

	DeferredHolder<AttachmentType<?>, AttachmentType<VirtualEntityLevelData>> VIRTUAL_ENTITIES =
			register("virtual_entities", () -> AttachmentType.builder(VirtualEntityLevelData::new).build());
	DeferredHolder<AttachmentType<?>, AttachmentType<ItemOperationState>> ITEM_OPERATIONS =
			register("item_operations", () -> AttachmentType.builder(ItemOperationState::new).build());
	DeferredHolder<AttachmentType<?>, AttachmentType<Float>> EGO_CROSSBOW_DAMAGE =
			register("ego_crossbow_damage", () -> AttachmentType.builder(() -> 0.0F).serialize(Codec.FLOAT.fieldOf("damage")).build());
	/// 临时实体状态栈；不持久化，变化通过独立数据包同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<EntityStateAttachment>> ENTITY_STATES =
			register("entity_states", () -> AttachmentType.builder(EntityStateAttachment::new).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<EntityDangerLevelState>> DANGER_LEVEL = register(
			"danger_level", () -> AttachmentType.builder(() -> EntityDangerLevelState.UNINITIALIZED)
					.serialize(EntityDangerLevelState.CODEC.fieldOf("state"))
					.sync(EntityDangerLevelState.STREAM_CODEC).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<Long>> HARMONY_SPEED_UNTIL = register(
			"harmony_speed_until", () -> AttachmentType.builder(() -> 0L).build());
	DeferredHolder<AttachmentType<?>, AttachmentType<PeriodicHealingComponent.State>> CURIO_HEALING = register(
			"curio_healing", () -> AttachmentType.builder(PeriodicHealingComponent.State::new).build());

	/// 保存剩余时间与冷却，死亡不复制；状态变化显式标脏，倒计时推进不发包。
	DeferredHolder<AttachmentType<?>, AttachmentType<ContinuousDamageState>> CONTINUOUS_DAMAGE = register(
			"continuous_damage", () -> AttachmentType.builder(() -> new ContinuousDamageState())
					.serialize(ContinuousDamageState.CODEC.fieldOf("effects"))
					.sync(new ContinuousDamageAttachmentSync()).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<DailyKillState>> EGO_EQUIPMENT = register(
			"ego_equipment", () -> AttachmentType.builder(() -> DailyKillState.EMPTY)
					.serialize(DailyKillState.CODEC.fieldOf("equipment")).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<EquipmentSynergyState>> EGO_SYNERGY = register(
			"ego_synergy", () -> AttachmentType.builder(EquipmentSynergyState::new).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<WeaponUseState>> WEAPON_USE = register(
			"weapon_use", () -> AttachmentType.builder(() -> WeaponUseState.EMPTY)
					.sync(WeaponUseState.STREAM_CODEC).build());

	/// 当前精神与灵魂值持久化并沿用 Neo 附件同步，死亡重生不复制，其他正常复制沿用附件机制。
	DeferredHolder<AttachmentType<?>, AttachmentType<LcResourceState>> LC_RESOURCES = register(
			"lc_resources", () -> AttachmentType.builder(LcDamageUtil::fullResources)
					.serialize(LcResourceState.CODEC.fieldOf("resources"))
					.sync(LcResourceState.STREAM_CODEC).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<ResourceBreakState>> RESOURCE_BREAK = register(
			"resource_break", () -> AttachmentType.builder(() -> ResourceBreakState.EMPTY)
					.serialize(ResourceBreakState.CODEC.fieldOf("state"))
					.sync(ResourceBreakState.STREAM_CODEC).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<ResourceRecoveryState>> RESOURCE_RECOVERY = register(
			"resource_recovery", () -> AttachmentType.builder(ResourceRecoveryState::new)
					.serialize(ResourceRecoveryState.CODEC.fieldOf("soul_depleted_until")).build());

	/// 固定四色护盾容量与剩余量持久化并同步，死亡重生不复制。
	DeferredHolder<AttachmentType<?>, AttachmentType<LcShieldState>> LC_SHIELDS = register(
			"lc_shields", () -> AttachmentType.builder(() -> LcShieldState.EMPTY)
					.serialize(LcShieldState.CODEC.fieldOf("shields")).sync(LcShieldState.STREAM_CODEC).build());

	/// 尸体上临时存储的重组进度
	DeferredHolder<AttachmentType<?>, AttachmentType<Float>> REASSEMBLY_PROGRESS =
			register("reassembly_progress", () -> AttachmentType.builder(() -> 0.0F).build());

	/// Level 中不持久化的服务端判断框和客户端调试镜像。
	DeferredHolder<AttachmentType<?>, AttachmentType<HitboxLevelData>> HITBOX_LEVEL_DATA =
			register("hitbox_level_data", () -> AttachmentType.builder(HitboxLevelData::new).build());

	/// 服务端 Level 中不持久化的可修改文本展示实例。
	DeferredHolder<AttachmentType<?>, AttachmentType<TextParticleLevelData>> TEXT_PARTICLE_LEVEL_DATA =
			register("text_particle_level_data", () -> AttachmentType.builder(TextParticleLevelData::new).build());

	/// 实体技能的增删修正，持久化并通过技能数据包同步；新键不读取旧的完整技能集合。
	DeferredHolder<AttachmentType<?>, AttachmentType<EntitySkillState>> ENTITY_SKILLS = register(
			"entity_skill_patch", () -> AttachmentType.builder(EntitySkillState::empty)
					.serialize(EntitySkillState.CODEC.fieldOf("skills"))
					.build());

	/// 实体动态拥有的技能组及其同时运行上限，持久化并通过技能数据包同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<Map<EntitySkillGroup, Integer>>> ENTITY_SKILL_GROUPS = register(
			"entity_skill_groups", () -> AttachmentType.builder(Map::<EntitySkillGroup, Integer>of)
					.serialize(LcCodecs.ENTITY_SKILL_GROUP_MAP_CODEC.fieldOf("groups"))
					.build());

	/// 当前运行的技能。运行态不持久化，生命周期变化由技能同步载荷发送。
	DeferredHolder<AttachmentType<?>, AttachmentType<EntitySkillRuntimeData>> ACTIVE_ENTITY_SKILLS = register(
			"active_entity_skills", () -> AttachmentType.builder(EntitySkillRuntimeData::new).build());

	/// 技能冷却，持久化并通过技能数据包同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<Map<Identifier, Long>>> ENTITY_SKILL_COOLDOWNS = register(
			"entity_skill_cooldowns", () -> AttachmentType.builder(Map::<Identifier, Long>of)
					.serialize(LcCodecs.ENTITY_SKILL_COOLDOWN_MAP_CODEC.fieldOf("cooldowns"))
					.copyOnDeath()
					.build());

	/// 技能冷却的速度计时基准与小数进度，仅持久化；显示沿用冷却到期时间。
	DeferredHolder<AttachmentType<?>, AttachmentType<EntitySkillCooldownClock>> ENTITY_SKILL_COOLDOWN_CLOCK = register(
			"entity_skill_cooldown_clock", () -> AttachmentType.builder(EntitySkillCooldownClock::new).build());

	/// 实体临时抓取关系，只同步当前移动限制，不持久化，也不随死亡复制。
	DeferredHolder<AttachmentType<?>, AttachmentType<EntityGrabState>> ENTITY_GRAB = register(
			"entity_grab", () -> AttachmentType.builder(EntityGrabState::new).sync(EntityGrabState.STREAM_CODEC).build());

	/// 实体持有的指挥家能力资格，持久化并通过指挥家数据包同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<ConductorAbilityState>> CONDUCTOR_ABILITIES = register(
			"conductor_ability_patch", () -> AttachmentType.builder(ConductorAbilityState::empty)
					.serialize(ConductorAbilityState.CODEC.fieldOf("abilities"))
					.build());

	/// 攻击段数，运行时不持久化但同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> ATTACK_COMBO = register(
			"attack_combo", () -> AttachmentType.builder(() -> 0).sync(ByteBufCodecs.VAR_INT).build());

	/// 实体指挥控制状态，持久化并通过指挥家数据包同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<ConductorUnitData>> CONDUCTOR_UNIT = register(
			"conductor_control_unit", () -> AttachmentType.serializable(ConductorUnitData::new).build());

	/// 运行期战斗记忆，不持久化也不随附件同步。
	DeferredHolder<AttachmentType<?>, AttachmentType<CombatMemory>> COMBAT_MEMORY = register(
			"combat_memory", () -> AttachmentType.builder(CombatMemory::new).build());
	/// 实体指挥控制的运行期上下文，不作为持久化状态保存。
	DeferredHolder<AttachmentType<?>, AttachmentType<ConductorUnitRuntime>> CONDUCTOR_RUNTIME = register(
			"conductor_runtime", () -> AttachmentType.builder(ConductorUnitRuntime::new).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<HordeParticipant>> HORDE_PARTICIPANT = register(
			"horde_participant", () -> AttachmentType.builder(() -> HordeParticipant.EMPTY)
					.serialize(HordeParticipant.CODEC.fieldOf("participant"))
					.sync(HordeParticipant.STREAM_CODEC).build());

	DeferredHolder<AttachmentType<?>, AttachmentType<Optional<PortraitBond>>> PORTRAIT_BOND = register(
			"portrait_bond", () -> AttachmentType.builder(Optional::<PortraitBond>empty)
					.serialize(PortraitBond.CODEC.optionalFieldOf("bond")).build());

	private static <T> DeferredHolder<AttachmentType<?>, AttachmentType<T>> register(
			String name, Supplier<AttachmentType<T>> factory) {
		return REGISTER.register(name, factory);
	}

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
	}
}
