package org.unitego.lobecorp.world.entity.state;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

import java.util.UUID;

public final class EntityStates {
	private EntityStates() {
	}

	public static <T> EntityStateHandle push(LivingEntity entity, EntityStateType<T> type, T value) {
		if (entity.level().isClientSide()) {
			return new EntityStateHandle(entity, type, UUID.randomUUID());
		}
		var attachment = entity.getData(LcAttachmentTypes.ENTITY_STATES);
		var id = attachment.getOrCreate(type).push(value);
		attachment.bump();
		return new EntityStateHandle(entity, type, id);
	}

	static boolean update(EntityStateHandle handle, Object value) {
		var entity = handle.entity();
		if (entity.level().isClientSide() || !(handle.type() instanceof EntityStateType<?> raw)) {
			return false;
		}
		return updateTyped(entity, raw, handle.id(), value);
	}

	@SuppressWarnings("unchecked")
	private static <T> boolean updateTyped(LivingEntity entity, EntityStateType<T> type, UUID id, Object value) {
		var attachment = entity.getData(LcAttachmentTypes.ENTITY_STATES);
		var stack = attachment.stack(type);
		if (stack == null || !stack.update(id, (T) value)) {
			return false;
		}
		attachment.bump();
		return true;
	}

	static boolean remove(EntityStateHandle handle) {
		var entity = handle.entity();
		if (entity.level().isClientSide()) {
			return false;
		}
		var attachment = entity.getData(LcAttachmentTypes.ENTITY_STATES);
		var type = handle.type();
		var stack = attachment.stack(type.id());
		if (stack == null || !stack.remove(handle.id())) {
			return false;
		}
		if (stack.isEmpty()) {
			attachment.remove(type.id());
		} else {
			attachment.bump();
		}
		return true;
	}

	public static EntityStateStack<?> stack(LivingEntity entity, Identifier id) {
		var attachment = entity.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
		if (attachment == null) {
			return null;
		}
		EntityStateType<?> type = EntityStateTypes.get(id);
		return type == null ? null : attachment.stack(type);
	}
}
