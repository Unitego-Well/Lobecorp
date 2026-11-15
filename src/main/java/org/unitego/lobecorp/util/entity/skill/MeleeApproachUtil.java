package org.unitego.lobecorp.util.entity.skill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.network.tc.MeleeApproachPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/// 服务端选定靠近速度，操作者在下一次自身移动中消费一次，位置继续由原版移动协议同步。
public class MeleeApproachUtil {
	/// 目标搜索半径（格，按水平中心距离计算）。
	private static final double RANGE = 3.0;
	/// 前方 45 度半角的余弦阈值。
	private static final double MIN_DOT = Math.cos(Math.toRadians(45.0));
	/// 默认移动速度下单次靠近的基础距离。
	private static final double DEFAULT_CLOSE = 1.1;
	/// 靠近距离的速度比例上下限，原地不动时按下限保证仍能贴上目标。
	private static final double MIN_SPEED_RATIO = 1.0;
	private static final double MAX_SPEED_RATIO = 2.5;
	/// 停靠在目标表面外的最小间隙，避免与目标包围盒重叠。
	private static final double SURFACE_GAP = 0.05;
	private static final Map<Entity, Pending> PENDING = Collections.synchronizedMap(new WeakHashMap<>());

	public static void approach(Player owner, IEgoWeapon weapon) {
		if (owner.level().isClientSide() || !owner.onGround() || !owner.isAlive()
				|| owner.isSpectator() || owner.isPassenger()) {
			return;
		}

		var look = Vec3.directionFromRotation(0, owner.getData(LcAttachmentTypes.ITEM_OPERATIONS).yaw);
		var forward = new Vec3(look.x, 0, look.z);
		if (forward.lengthSqr() < 1.0E-6) {
			return;
		}
		forward = forward.normalize();

		LivingEntity best = null;
		double bestDot = MIN_DOT;
		double bestGap = 0;
		for (var entity : owner.level().getEntities(owner, owner.getBoundingBox().inflate(RANGE))) {
			if (!(entity instanceof LivingEntity target) || !target.isAlive() || target.isSpectator()
					|| target.isPassenger() && target.getVehicle() == owner
					|| !EgoEquipmentUtil.accepts(owner, target, weapon)) {
				continue;
			}
			var offset = target.position().subtract(owner.position());
			var horizontal = new Vec3(offset.x, 0, offset.z);
			double distance = horizontal.length();
			if (distance > RANGE || distance < 1.0E-4) {
				continue;
			}
			double dot = horizontal.scale(1 / distance).dot(forward);
			if (dot < bestDot || dot < MIN_DOT) {
				continue;
			}
			double gap = distance - (owner.getBbWidth() + target.getBbWidth()) * 0.5;
			if (gap <= SURFACE_GAP || !owner.hasLineOfSight(target)) {
				continue;
			}
			best = target;
			bestDot = dot;
			bestGap = gap;
		}
		if (best == null) {
			return;
		}

		var delta = owner.getDeltaMovement();
		double speed = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
		double reference = Math.max(1.0E-4, owner.getAttributeValue(Attributes.MOVEMENT_SPEED));
		double ratio = Mth.clamp(speed / reference, MIN_SPEED_RATIO, MAX_SPEED_RATIO);
		double travel = Math.min(bestGap - SURFACE_GAP, DEFAULT_CLOSE * ratio);
		if (travel <= 1.0E-4) {
			return;
		}

		var direction = best.position().subtract(owner.position()).multiply(1, 0, 1).normalize();
		var velocity = direction.scale(travel);
		if (owner instanceof ServerPlayer player) {
			PacketDistributor.sendToPlayer(player, new MeleeApproachPayload(velocity.x, velocity.z));
		} else {
			queue(owner, velocity.x, velocity.z);
		}
	}

	public static void queue(Entity entity, double horizontalX, double horizontalZ) {
		if (!Double.isFinite(horizontalX) || !Double.isFinite(horizontalZ)) {
			return;
		}
		var velocity = new Vec3(horizontalX, 0, horizontalZ);
		synchronized (PENDING) {
			var previous = PENDING.get(entity);
			PENDING.put(entity, new Pending(previous != null && previous.tick() == entity.tickCount
					? previous.velocity().add(velocity) : velocity, entity.tickCount));
		}
	}

	public static Vec3 consume(Entity entity, MoverType moverType, Vec3 movement) {
		if (moverType != MoverType.SELF) {
			return movement;
		}
		var pending = PENDING.remove(entity);
		if (pending == null || entity.tickCount - pending.tick() > 2
				|| !entity.isAlive() || entity.isPassenger()) {
			return movement;
		}
		return movement.add(pending.velocity());
	}

	private record Pending(Vec3 velocity, int tick) {
	}
}
