package org.unitego.lobecorp.util.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.unitego.lobecorp.registry.world.tag.LcEntityTypeTags;

import java.util.Optional;

public class EntityUtil {
	public static boolean isBoss(LivingEntity entity) {
		return entity.is(Tags.EntityTypes.BOSSES) || entity.is(LcEntityTypeTags.BOSS);
	}

	/// 从攻击者眼睛位置沿视线方向，计算射线与目标 AABB 的交点。
	public static Optional<Vec3> getHitPosOnAABB(LivingEntity attacker, Entity target) {
		Vec3 eyePos = attacker.getEyePosition();
		Vec3 lookVec = attacker.getLookAngle();
		AABB bb = target.getBoundingBox();
		double dist = eyePos.distanceTo(target.position()) + bb.getXsize() + bb.getYsize() + bb.getZsize();
		return bb.clip(eyePos, eyePos.add(lookVec.scale(dist)));
	}
}
