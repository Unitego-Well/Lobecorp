package org.unitego.lobecorp.world.entity.state;

import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

public final class EntityStateHandle {
	private final LivingEntity entity;
	private final EntityStateType<?> type;
	private final UUID id;

	EntityStateHandle(LivingEntity entity, EntityStateType<?> type, UUID id) {
		this.entity = entity;
		this.type = type;
		this.id = id;
	}

	public UUID id() {
		return id;
	}

	public boolean update(Object value) {
		return EntityStates.update(this, value);
	}

	public boolean remove() {
		return EntityStates.remove(this);
	}

	LivingEntity entity() {
		return entity;
	}

	EntityStateType<?> type() {
		return type;
	}
}
