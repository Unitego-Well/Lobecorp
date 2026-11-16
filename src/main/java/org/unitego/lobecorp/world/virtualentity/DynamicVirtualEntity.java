package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class DynamicVirtualEntity extends VirtualEntity {
	private Vec3 previousPosition = Vec3.ZERO;
	private Vec3 velocity = Vec3.ZERO;

	public DynamicVirtualEntity(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public Vec3 previousPosition() {
		return previousPosition;
	}

	public Vec3 velocity() {
		return velocity;
	}

	public void setVelocity(Vec3 value) {
		velocity = value;
		markDirty();
	}

	@Override
	public boolean needsTick() {
		return true;
	}

	@Override
	public void tick() {
		predictMotion();
	}

	public void predictMotion() {
		previousPosition = position();
		setPosition(position().add(velocity));
	}
}
