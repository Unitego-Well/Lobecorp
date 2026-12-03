package org.unitego.lobecorp.world.hitbox;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxGeometry;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxSweep;

import java.util.Comparator;
import java.util.List;

final class HitboxQuery {
	private final HitboxInstance instance;
	private final HitboxSweep sweep;

	HitboxQuery(HitboxInstance instance) {
		this.instance = instance;
		var current = HitboxGeometry.Pose.of(instance);
		var previous = instance.isSwept() ? instance.sweepHistory() : null;
		sweep = HitboxSweep.prepare(previous, current, instance.sampledSweep(), instance.isContinuousSampledSweep());
	}

	List<Entity> candidates() {
		var candidates = instance.level().getEntities(instance.source(), sweep.bounds(), instance::accepts);
		candidates.sort(Comparator.comparingDouble(target -> target.getBoundingBox().getCenter()
				.distanceToSqr(instance.position())));
		return candidates;
	}

	@Nullable HitboxEffectContext contact(Entity target) {
		var level = instance.level();
		if (target.level() != level || target.isRemoved() || !instance.accepts(target)
				|| !instance.canAttempt(target, level.getGameTime())) {
			return null;
		}

		var position = sweep.contact(target.getBoundingBox());
		return position == null || !hasLineOfSight(target) ? null
				: new HitboxEffectContext(level, instance, instance.source(), target, position);
	}

	private boolean hasLineOfSight(Entity target) {
		if (instance.lineOfSightMode() == HitboxLineOfSightMode.UNRESTRICTED) {
			return true;
		}

		var source = instance.source();
		var starts = instance.lineOfSightMode() == HitboxLineOfSightMode.ENTITY_TO_ENTITY && source != null
				? samplePoints(source.getBoundingBox()) : List.of(instance.position());
		var ends = samplePoints(target.getBoundingBox());
		var collision = source == null ? CollisionContext.empty() : CollisionContext.of(source);
		for (Vec3 start : starts) {
			for (Vec3 end : ends) {
				var result = instance.level().clip(new ClipContext(start, end,
						ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, collision));
				if (result.getType() == HitResult.Type.MISS) {
					return true;
				}
			}
		}

		return false;
	}

	private static List<Vec3> samplePoints(AABB bounds) {
		Vec3 center = bounds.getCenter();
		return List.of(
				center,
				new Vec3(bounds.minX, center.y, center.z),
				new Vec3(bounds.maxX, center.y, center.z),
				new Vec3(center.x, bounds.minY, center.z),
				new Vec3(center.x, bounds.maxY, center.z),
				new Vec3(center.x, center.y, bounds.minZ),
				new Vec3(center.x, center.y, bounds.maxZ)
		);
	}
}
