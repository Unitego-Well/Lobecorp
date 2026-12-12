package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.world.level.Level;

import java.util.function.BiFunction;

public record VirtualEntityType<T extends VirtualEntity>(
		BiFunction<VirtualEntityType<T>, Level, T> factory, int trackingRange, boolean synchronizedState) {
	public VirtualEntityType(BiFunction<VirtualEntityType<T>, Level, T> factory, int trackingRange) {
		this(factory, trackingRange, true);
	}

	public VirtualEntityType {
		if (trackingRange <= 0) {
			throw new IllegalArgumentException("Invalid tracking range");
		}
	}

	public T create(Level level) {
		return factory.apply(this, level);
	}
}
