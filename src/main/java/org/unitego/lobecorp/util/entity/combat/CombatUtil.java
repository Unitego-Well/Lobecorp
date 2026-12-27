package org.unitego.lobecorp.util.entity.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.combat.CombatData;
import org.unitego.lobecorp.world.entity.combat.CombatPolicy;
import org.unitego.lobecorp.world.entity.combat.ICombatant;
import org.unitego.lobecorp.world.horde.HordeParticipant;

import java.util.UUID;
import java.util.function.Predicate;

// 世界由实体持有，查询入口不负责关闭它。
@SuppressWarnings("resource")
public class CombatUtil {
	public static boolean isIndiscriminate(Entity entity) {
		return entity instanceof ICombatant combatant && combatant.getCombatPolicy() == CombatPolicy.INDISCRIMINATE;
	}

	public static boolean acceptsControl(Entity entity) {
		return !HordeParticipant.isEvent(entity)
				&& (!(entity instanceof ICombatant combatant) || combatant.acceptsConductorControl());
	}

	public static boolean participates(Entity entity) {
		if (entity instanceof ICombatant) {
			return true;
		}

		CombatData data = data(entity);
		return data != null && data.affiliation(entity.getUUID()) != null;
	}

	private static @Nullable CombatData data(Entity entity) {
		return entity.level() instanceof ServerLevel level ? CombatData.get(level.getServer()) : null;
	}

	/// 查询归属事实，不因狂暴或控制资格改变；不调用原版 isAlliedTo，避免桥接递归。
	public static boolean isAllied(Entity first, Entity second) {
		return ModContributions.active().allied(first, second);
	}

	public static boolean canTarget(Entity attacker, Entity target) {
		return canTarget(attacker, target, isAllied(attacker, target));
	}

	/// 客户端可传入目录中的阵营快照，服务端仍独立查询权威归属。
	public static boolean canTarget(Entity attacker, Entity target, boolean allied) {
		if (target == attacker || !canTargetInLevel(attacker.level(), target)) {
			return false;
		}

		return isIndiscriminate(attacker) || isIndiscriminate(target)
				|| !allied && !attacker.isAlliedTo(target);
	}

	public static boolean canTargetInLevel(Level level, Entity target) {
		return target.level() == level && target.isAlive() && target.isAttackable() && !target.isSpectator()
				&& (!(target instanceof LivingEntity living) || living.attackable())
				&& (!(target instanceof Player player) || !player.isCreative());
	}

	public static boolean wantsTarget(Mob attacker, Entity target) {
		if (!canTarget(attacker, target)) {
			return false;
		}
		if (isIndiscriminate(attacker)) {
			return true;
		}
		if (attacker instanceof ICombatant combatant) {
			return switch (combatant.getCombatPolicy()) {
				case HOSTILES_AND_ATTACKERS -> target instanceof Enemy || wasAttackedBy(attacker, target);
				case ALL_NON_ALLIES, INDISCRIMINATE -> true;
			};
		}

		return target == attacker.getLastHurtByMob();
	}

	public static boolean canHarm(LivingEntity attacker, LivingEntity target) {
		return ModContributions.active().canHarm(attacker, target);
	}

	public static boolean isEnemy(Entity first, Entity second) {
		CombatData data = data(first);
		return canTarget(first, second) && (isIndiscriminate(first)
				|| data != null && data.enemies(first.getUUID(), second.getUUID()));
	}

	public static void recordAttack(LivingEntity victim, LivingEntity attacker) {
		if (!victim.level().isClientSide() && victim != attacker) {
			victim.getData(LcAttachmentTypes.COMBAT_MEMORY).recordAttacker(attacker.getUUID());
		}
	}

	private static boolean wasAttackedBy(LivingEntity entity, Entity attacker) {
		return entity.hasData(LcAttachmentTypes.COMBAT_MEMORY)
				&& entity.getData(LcAttachmentTypes.COMBAT_MEMORY).wasAttackedBy(attacker.getUUID());
	}

	public static void rememberSharedTarget(Mob mob, @Nullable LivingEntity target) {
		if (target == null && !mob.hasData(LcAttachmentTypes.COMBAT_MEMORY)) {
			return;
		}
		mob.getData(LcAttachmentTypes.COMBAT_MEMORY).setSharedTarget(target == null ? null : target.getUUID());
	}

	public static boolean isSharedTarget(Mob mob, LivingEntity target) {
		if (!mob.hasData(LcAttachmentTypes.COMBAT_MEMORY)) {
			return false;
		}

		UUID sharedTarget = mob.getData(LcAttachmentTypes.COMBAT_MEMORY).sharedTarget();
		return target.getUUID().equals(sharedTarget);
	}

	public static @Nullable LivingEntity findSharedTarget(Mob mob, Predicate<LivingEntity> acceptsTarget) {
		return ModContributions.active().sharedTarget(mob, acceptsTarget);
	}

	public static void clearRuntime(LivingEntity entity) {
		entity.removeData(LcAttachmentTypes.COMBAT_MEMORY);
	}
}
