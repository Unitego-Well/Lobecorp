package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

public class DynamicVirtualEntity extends VirtualEntity {
	private static final int MAX_PREDICTION_TICKS = 20;
	private long snapshotTick = Long.MIN_VALUE;
	private Vec3 velocity = Vec3.ZERO;
	private boolean predictedStop;
	private long simulatedTick = Long.MIN_VALUE;
	private long localTick;

	public DynamicVirtualEntity(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public Vec3 velocity() {
		return velocity;
	}

	public void setVelocity(Vec3 value) {
		if (!velocity.equals(value)) {
			advanceVelocity(value);
			markDirty();
		}
	}

	protected void advanceVelocity(Vec3 value) {
		velocity = value;
	}

	protected void stopMotion() {
		if (isMirror()) {
			predictedStop = true;
		} else {
			remove();
		}
	}

	protected HitResult firstContact(Vec3 end, @Nullable Entity owner, double searchMargin, Predicate<Entity> accepts) {
		var start = position();
		var context = owner == null ? CollisionContext.empty() : CollisionContext.of(owner);
		var block = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
		if (owner == null) {
			return block;
		}
		var clipped = block.getLocation();
		var hit = ProjectileUtil.getEntityHitResult(owner, start, clipped, new AABB(start, clipped).inflate(searchMargin),
				accepts, start.distanceToSqr(clipped));
		return hit == null ? block : hit;
	}

	protected boolean loaded(Vec3 point) {
		return level().hasChunk(SectionPos.posToSectionCoord(point.x), SectionPos.posToSectionCoord(point.z));
	}

	@Override
	public boolean needsTick() {
		return true;
	}

	@Override
	public void tick() {
		advancePosition(position().add(velocity));
	}

	public void predictMotion() {
		long now = level().getGameTime();
		long elapsed = Math.clamp(now - localTick, 0L, MAX_PREDICTION_TICKS);
		localTick = now;
		if (snapshotTick != Long.MIN_VALUE) {
			advanceMirror(Math.min(snapshotTick + MAX_PREDICTION_TICKS, simulatedTick + elapsed));
		}
	}

	public void reconcileMotion(long serverTick, Vec3 value) {
		long now = level().getGameTime();
		long target = simulatedTick == Long.MIN_VALUE ? serverTick : simulatedTick + Math.max(0, now - localTick);
		localTick = now;
		snapshotTick = serverTick;
		simulatedTick = serverTick;
		predictedStop = false;
		advanceVelocity(value);
		advanceMirror(Math.clamp(target, serverTick, serverTick + MAX_PREDICTION_TICKS));
	}

	private void advanceMirror(long target) {
		while (simulatedTick < target) {
			simulatedTick++;
			if (!predictedStop && host().isAvailable(this)) {
				tick();
			}
		}
	}
}
