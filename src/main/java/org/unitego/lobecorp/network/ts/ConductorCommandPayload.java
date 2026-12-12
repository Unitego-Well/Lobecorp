package org.unitego.lobecorp.network.ts;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.conductor.ability.EntitySkillConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorTargeting;
import org.unitego.lobecorp.conductor.control.ConductorController;
import org.unitego.lobecorp.conductor.control.ConductorFormation;
import org.unitego.lobecorp.conductor.control.ConductorPointAttack;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.conductor.world.ConductorChunkLoading;
import org.unitego.lobecorp.network.tc.ConductorSnapshotPayload;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.registry.world.entity.skill.SweeperSkills;
import org.unitego.lobecorp.util.conductor.ConductorUtil;

import java.util.*;

/// 客户端到服务端的指挥家命令载荷及服务器校验入口。
public record ConductorCommandPayload(Action action, String team, String otherTeam,
                                      List<UUID> units, UUID target, double x, double y, double z,
                                      ConductorData.BehaviorState mode, boolean flag, String skill, int color,
                                      TargetSelection targetSelection, ConductorData.FormationMode formationMode,
                                      ConductorData.CombatBehavior combatBehavior) implements IToServerPayload {
	/// 载荷类型的稳定标识，必须与收发两端的协议登记一致。
	public static final Type<ConductorCommandPayload> TYPE = Lobecorp.type("conductor_command");
	/// 载荷的二进制编解码契约，字段读写顺序必须保持一致。
	public static final StreamCodec<RegistryFriendlyByteBuf, ConductorCommandPayload> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public @NonNull ConductorCommandPayload decode(@NonNull RegistryFriendlyByteBuf buffer) {
			Action action = LcWireEnums.CONDUCTOR_ACTION.read(buffer);
			String team = buffer.readUtf();
			String otherTeam = buffer.readUtf();
			int count = buffer.readVarInt();

			if (count < 0 || count > MAX_UNITS) {
				throw new IllegalArgumentException("Invalid conductor unit count: " + count);
			}

			List<UUID> units = new ArrayList<>(count);

			for (int index = 0; index < count; index++) {
				units.add(buffer.readUUID());
			}

			UUID target = buffer.readUUID();
			double x = buffer.readDouble();
			double y = buffer.readDouble();
			double z = buffer.readDouble();
			ConductorData.BehaviorState mode = LcWireEnums.BEHAVIOR_STATE.read(buffer);
			boolean flag = buffer.readBoolean();
			String skill = buffer.readUtf();
			int color = buffer.readInt();
			TargetSelection targetSelection = LcWireEnums.TARGET_SELECTION.read(buffer);
			return new ConductorCommandPayload(action, team, otherTeam, units, target, x, y, z,
					mode, flag, skill, color, targetSelection, LcWireEnums.FORMATION.read(buffer),
					LcWireEnums.COMBAT_BEHAVIOR.read(buffer));
		}

		@Override
		public void encode(@NonNull RegistryFriendlyByteBuf buffer, @NonNull ConductorCommandPayload payload) {
			LcWireEnums.CONDUCTOR_ACTION.write(buffer, payload.action);
			buffer.writeUtf(payload.team);
			buffer.writeUtf(payload.otherTeam);
			buffer.writeVarInt(payload.units.size());

			for (UUID uuid : payload.units) {
				buffer.writeUUID(uuid);
			}

			buffer.writeUUID(payload.target);
			buffer.writeDouble(payload.x);
			buffer.writeDouble(payload.y);
			buffer.writeDouble(payload.z);
			LcWireEnums.BEHAVIOR_STATE.write(buffer, payload.mode);
			buffer.writeBoolean(payload.flag);
			buffer.writeUtf(payload.skill);
			buffer.writeInt(payload.color);
			LcWireEnums.TARGET_SELECTION.write(buffer, payload.targetSelection);
			LcWireEnums.FORMATION.write(buffer, payload.formationMode);
			LcWireEnums.COMBAT_BEHAVIOR.write(buffer, payload.combatBehavior);
		}
	};
	/// 单条指挥命令允许携带的单位数量上限，单位为 UUID 条目。
	public static final int MAX_UNITS = 1024;

	public static ConductorCommandPayload of(Action action, String team, String otherTeam,
	                                         List<UUID> units, UUID target, double x, double y, double z,
	                                         ConductorData.BehaviorState mode, boolean flag, String skill) {
		return new ConductorCommandPayload(action, team, otherTeam, List.copyOf(units), target,
				x, y, z, mode, flag, skill, 0, TargetSelection.NONE, ConductorData.FormationMode.FORMATION, ConductorData.CombatBehavior.PASSIVE);
	}

	public static ConductorCommandPayload of(Action action, String team, String otherTeam,
	                                         List<UUID> units, UUID target, double x, double y, double z,
	                                         ConductorData.ControlMode mode, boolean flag, String skill) {
		return of(action, team, otherTeam, units, target, x, y, z, mode.behaviorState(), flag, skill);
	}

	public static ConductorCommandPayload of(Action action, String team, String otherTeam,
	                                         List<UUID> units, UUID target, double x, double y, double z,
	                                         ConductorData.BehaviorState mode, boolean flag, String skill,
	                                         TargetSelection targetSelection) {
		return new ConductorCommandPayload(action, team, otherTeam, List.copyOf(units), target,
				x, y, z, mode, flag, skill, 0, targetSelection, ConductorData.FormationMode.FORMATION, ConductorData.CombatBehavior.PASSIVE);
	}

	public static ConductorCommandPayload of(Action action, String team, String otherTeam,
	                                         List<UUID> units, UUID target, double x, double y, double z,
	                                         ConductorData.ControlMode mode, boolean flag, String skill,
	                                         TargetSelection targetSelection) {
		return of(action, team, otherTeam, units, target, x, y, z, mode.behaviorState(), flag, skill, targetSelection);
	}

	public static ConductorCommandPayload color(String team, int color) {
		return new ConductorCommandPayload(Action.SET_COLOR, team, "", List.of(), new UUID(0L, 0L),
				0.0D, 0.0D, 0.0D, ConductorData.BehaviorState.IDLE, false, "", color, TargetSelection.NONE, ConductorData.FormationMode.FORMATION, ConductorData.CombatBehavior.PASSIVE);
	}

	private static IConductorAbility conductorAbility(Mob mob, String id) {
		Identifier identifier = ConductorUtil.parseIdentifier(id);
		return identifier == null ? null : ConductorUtil.ability(mob, identifier);
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		apply(player);
	}

	public ConductorCommandPayload withFormationMode(ConductorData.FormationMode nextMode) {
		return new ConductorCommandPayload(action, team, otherTeam, units, target, x, y, z,
				mode, flag, skill, color, targetSelection, nextMode, combatBehavior);
	}

	public ConductorCommandPayload withCombatBehavior(ConductorData.CombatBehavior nextBehavior) {
		return new ConductorCommandPayload(action, team, otherTeam, units, target, x, y, z,
				mode, flag, skill, color, targetSelection, formationMode, nextBehavior);
	}

	@Override
	public @NonNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void apply(ServerPlayer player) {
		ConductorData data = ConductorData.get(player.level().getServer());

		if (action == Action.SNAPSHOT) {
			ConductorSnapshotPayload.send(player, data, units);
			return;
		}

		if (team.isBlank()) {
			return;
		}

		switch (action) {
			case CREATE_TEAM -> data.putTeam(team);
			case ASSIGN -> {
				if (data.team(team) == null) {
					return;
				}

				for (UUID uuid : units) {
					Entity entity = player.level().getEntity(uuid);

					if (entity instanceof Mob mob) {
						data.join(mob, team);
					}
				}
			}

			case RELEASE -> releaseUnits(player, data);
			case SET_COMBAT_BEHAVIOR -> updateCombatBehavior(player, data);
			case SET_MODE -> updateBehaviorState(player, data);
			case SET_ATTACK_MODE -> updateAttackMode(data);
			case MOVE -> ConductorFormation.issue(player, data, units, x, y, z, formationMode);
			case ATTACK, ATTACK_POINT, STOP -> issueAttackCommand(player, data);
			case HOSTILITY -> {
				ConductorData.Team first = data.team(team);
				ConductorData.Team second = data.team(otherTeam);

				if (first == null || second == null || team.equals(otherTeam)) {
					return;
				}

				Set<String> firstEnemies = new HashSet<>(first.enemies());
				Set<String> secondEnemies = new HashSet<>(second.enemies());

				if (flag) {
					firstEnemies.add(otherTeam);
					secondEnemies.add(team);
				} else {
					firstEnemies.remove(otherTeam);
					secondEnemies.remove(team);
				}

				data.putTeam(new ConductorData.Team(team, Set.copyOf(firstEnemies), first.forceLoad(), first.color()));
				data.putTeam(new ConductorData.Team(otherTeam, Set.copyOf(secondEnemies), second.forceLoad(), second.color()));
			}

			case FORCE_LOAD -> updateForceLoad(player, data);
			case CAST -> castAbilities(player, data);
			case AIM, END_MANUAL_CONTROL -> {
				if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
					return;
				}
				updateManualAim(player, data);
				return;
			}

			case SET_COLOR -> {
				ConductorData.Team current = data.team(team);

				if (current != null) {
					data.putTeam(current.withColor(color));
				}
			}
		}

		ConductorSnapshotPayload.sendAll(player.level().getServer(), data);
	}

	/// 释放指挥单位并按原顺序停止实体控制。
	private void releaseUnits(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			ConductorData.Unit unit = data.unit(uuid);

			if (unit != null) {
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

				if (level != null && level.getEntity(uuid) instanceof Mob mob) {
					ConductorController.stop(mob);
				}
			}

			data.remove(uuid);
		}
	}

	/// 更新战斗行为，并清理已加载单位的共享目标。
	private void updateCombatBehavior(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit != null) {
				data.update(uuid, state -> state.behavior = combatBehavior);
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

				if (level != null && level.getEntity(uuid) instanceof Mob mob) {
					ConductorController.resetSharedTarget(mob);
				}
			}
		}
	}

	/// 按单位当前位置或已有原点更新行为状态。
	private void updateBehaviorState(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit != null) {
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));
				Entity entity = level == null ? null : level.getEntity(uuid);
				ConductorData.Position origin = entity instanceof Mob mob
						? ConductorData.Position.of(mob.position()) : unit.origin();
				data.update(uuid, state -> {
					state.activity = mode == ConductorData.BehaviorState.IDLE ? ConductorData.BehaviorState.GUARD : mode;
					state.origin = origin == null ? null : origin.vector();
				});
			}
		}
	}

	/// 更新所选单位的手动或自动攻击模式。
	private void updateAttackMode(ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit != null) {
				data.update(uuid, state -> state.attack = flag
						? ConductorData.AttackState.MANUAL : ConductorData.AttackState.AUTO);
			}
		}
	}

	/// 按原有资格校验执行攻击、点攻击或停止命令。
	private void issueAttackCommand(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit == null) {
				continue;
			}

			if (action == Action.ATTACK) {
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));
				Entity selectedTarget = level == null || target == null ? null : level.getEntity(target);

				if (selectedTarget instanceof LivingEntity living && living.isAlive()
						&& data.canTarget(uuid, living)) {
					if (level.getEntity(uuid) instanceof Mob mob) {
						ConductorController.stop(mob);
					}
					data.update(uuid, state -> state.command(ConductorData.OrderType.ATTACK, living.getUUID(), new Vec3(x, y, z)));
				}
			} else if (action == Action.ATTACK_POINT) {
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

				if (level != null && level.getEntity(uuid) instanceof Mob mob
						&& ConductorPointAttack.supports(mob)) {
					ConductorController.stop(mob);
					data.update(uuid, state -> state.command(ConductorData.OrderType.ATTACK_POINT, null, new Vec3(x, y, z)));
				}
			} else {
				data.update(uuid, state -> {
					state.command(ConductorData.OrderType.NONE, null, state.destination);
					state.moveResult = unit.order() == ConductorData.OrderType.MOVE || unit.order() == ConductorData.OrderType.RETURN
							? ConductorData.MoveResult.CANCELED : ConductorData.MoveResult.NONE;
				});
				ServerLevel level = player.level().getServer().getLevel(
						ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

				if (level != null && level.getEntity(uuid) instanceof Mob mob) {
					ConductorController.stop(mob);
				}
			}
		}
	}

	/// 更新团队加载规则后通知既有区块加载系统。
	private void updateForceLoad(ServerPlayer player, ConductorData data) {
		ConductorData.Team current = data.team(team);

		if (current != null) {
			data.putTeam(new ConductorData.Team(team, current.enemies(), flag, current.color()));
			ConductorChunkLoading.update(player.level().getServer(), data);
		}
	}

	/// 在服务端校验单位和目标后提交能力施放，保留未加载清道夫的工作命令。
	private void castAbilities(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit == null) {
				continue;
			}

			ServerLevel level = player.level().getServer().getLevel(
					ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

			if (level == null || !(level.getEntity(uuid) instanceof Mob mob) || !mob.isAlive()) {
				ConductorData.MemberInfo info = data.memberInfo(uuid);

				if ((level == null || level.getEntity(uuid) == null) && targetSelection == TargetSelection.NONE
						&& info != null && info.type().equals(OrdealEntityTypes.SWEEPER.getId().toString())) {
					ConductorData.OrderType work = skill.equals(SweeperSkills.SWEEP.getId().toString())
							? ConductorData.OrderType.CLEANUP : skill.equals(SweeperSkills.REASSEMBLE.getId().toString())
							? ConductorData.OrderType.REASSEMBLE : null;

					if (work != null) {
						data.update(uuid, state -> state.command(work, null, info.position().vector()));
					}
				}

				continue;
			}

			Entity selectedTarget = target == null ? null : level.getEntity(target);

			if (ConductorUtil.get(mob) == null) {
				continue;
			}
			IConductorAbility ability = conductorAbility(mob, skill);

			if (ability == null) {
				continue;
			}

			if (!ConductorController.canBeginCast(mob, ability)) {
				continue;
			}

			Vec3 castTarget = null;
			Entity castEntity = null;

			if ((ability.targetKind() == IConductorTargeting.TargetKind.ENTITY
					|| ability.targetKind() == IConductorTargeting.TargetKind.EITHER)
					&& targetSelection == TargetSelection.ENTITY) {
				if (!(selectedTarget instanceof LivingEntity living) || !living.isAlive()
						|| !data.canTarget(uuid, living)) {
					continue;
				}

				Vec3 position = ability.targetPosition(mob, living, new Vec3(x, y, z));

				if (!ability.canTarget(mob, living) || !ability.isWithinRange(mob, position)) {
					if (ability.targetKind() != IConductorTargeting.TargetKind.EITHER) {
						continue;
					}
					Vec3 corrected = ability.correctPosition(mob, position);

					if (!ability.canTargetPosition(mob, corrected)) {
						continue;
					}
					castTarget = corrected;
				} else {
					castEntity = living;
					castTarget = position;
				}
			} else if ((ability.targetKind() == IConductorTargeting.TargetKind.POSITION
					|| ability.targetKind() == IConductorTargeting.TargetKind.EITHER)
					&& targetSelection == TargetSelection.POSITION) {
				Vec3 requested = flag && ability.directional() ? ability.facingPosition(mob) : new Vec3(x, y, z);
				Vec3 position = ability.correctPosition(mob, requested);

				if (!ability.canTargetPosition(mob, position)) {
					continue;
				}
				castTarget = position;
			} else if (ability.targetKind() != IConductorTargeting.TargetKind.SELF
					|| targetSelection != TargetSelection.NONE) {
				continue;
			}

			ConductorController.beginCommandedCast(mob, data, ability, castEntity, castTarget);
		}
	}

	/// 维护已有手动技能的瞄准或结束控制，不发送普通命令快照。
	private void updateManualAim(ServerPlayer player, ConductorData data) {
		for (UUID uuid : units) {
			if (!data.acceptsControl(uuid)) {
				continue;
			}
			ConductorData.Unit unit = data.unit(uuid);

			if (unit == null || !team.equals(unit.team())) {
				continue;
			}
			ServerLevel level = player.level().getServer().getLevel(
					ResourceKey.create(Registries.DIMENSION, Identifier.parse(unit.dimension())));

			if (level == null || !(level.getEntity(uuid) instanceof Mob mob) || !mob.isAlive()
					|| !(conductorAbility(mob, skill) instanceof EntitySkillConductorAbility.Laser laser)) {
				continue;
			}

			if (action == Action.END_MANUAL_CONTROL) {
				laser.releaseControl(mob);
				continue;
			}

			Entity selectedTarget = targetSelection == TargetSelection.ENTITY ? level.getEntity(target) : null;
			LivingEntity living = selectedTarget instanceof LivingEntity candidate && candidate.isAlive()
					&& data.canTarget(uuid, candidate) && laser.canTarget(mob, candidate)
					&& laser.isWithinRange(mob, candidate.position()) ? candidate : null;
			laser.updateAim(mob, living, new Vec3(x, y, z), flag);
		}
	}

	public enum TargetSelection {
		NONE,
		ENTITY,
		POSITION
	}

	public enum Action {
		SNAPSHOT,
		CREATE_TEAM,
		ASSIGN,
		RELEASE,
		SET_MODE,
		MOVE,
		ATTACK,
		HOSTILITY,
		FORCE_LOAD,
		CAST,
		SET_COLOR,
		SET_ATTACK_MODE,
		STOP,
		ATTACK_POINT,
		SET_COMBAT_BEHAVIOR,
		/// 更新当前手动持续技能的瞄准，不重新发起施放。
		AIM,
		END_MANUAL_CONTROL
	}
}
