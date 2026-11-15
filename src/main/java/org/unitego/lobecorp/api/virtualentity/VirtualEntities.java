package org.unitego.lobecorp.api.virtualentity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntityEventPayload;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntitySync;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.Objects;

public interface VirtualEntities {
	int DEFAULT_EVENT_LIFETIME = 20;

	static void broadcastEvent(VirtualEntity entity, int event) {
		broadcastEvent(entity, event, DEFAULT_EVENT_LIFETIME);
	}

	static void broadcastEvent(VirtualEntity entity, int event, int lifetimeTicks) {
		if (entity == null || entity.isRemoved() || lifetimeTicks < 1) {
			return;
		}
		if (entity.level() instanceof ServerLevel level) {
			var position = entity.position();
			PacketDistributor.sendToPlayersNear(level, null, position.x, position.y, position.z,
					entity.type().trackingRange(), new VirtualEntityEventPayload(level.dimension().identifier(),
							Objects.requireNonNull(LcRegistries.VIRTUAL_ENTITY_TYPE.getKey(entity.type())),
							data(level).allocateEvent(), entity.id(), position, event, level.getGameTime() + lifetimeTicks));
		}
	}

	static VirtualEntityLevelData data(Level level) {
		return level.getData(LcAttachmentTypes.VIRTUAL_ENTITIES);
	}

	static <T extends VirtualEntity> T add(T entity) {
		if (entity.isRemoved() || entity.isAvailable()) {
			return entity;
		}

		var data = data(entity.level());
		entity.attach(data.allocate(), false, entity.level().getGameTime());
		data.add(entity);
		return entity;
	}

	static void removed(VirtualEntity entity) {
		LcAttachments.releaseTarget(entity);
	}

	static void removeForSkillRuntime(EntitySkillRuntime<?> runtime) {
		var level = runtime.owner().level();
		if (level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			for (var entity : data(level).entities().values()) {
				if (entity.boundSkillRuntime() == runtime) {
					entity.remove();
				}
			}
		}
	}

	static void tick(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		var data = data(level);
		data.beginTick();
		try {
			for (var entity : data.entities().values()) {
				if (entity.isRemoved()) {
					continue;
				}
				if (entity.hasUnavailableBoundSource()) {
					entity.remove();
				} else if ((!entity.isExpired() || entity.ageTicks() == entity.lifetimeTicks()) && entity.needsTick()) {
					entity.tick();
				}
			}
		} finally {
			data.endTick();
		}
		if (level.isClientSide()) {
			for (var entity : data.mirrors().values()) {
				if (!entity.isRemoved() && entity instanceof DynamicVirtualEntity) {
					entity.tick();
				}
			}
		}
	}

	static void finishTick(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		var data = data(level);
		for (var entity : data.entities().values()) {
			if (!entity.isRemoved() && entity.isExpired()) {
				entity.remove();
			}
		}
		if (level instanceof ServerLevel server) {
			VirtualEntitySync.send(server, data);
		}
		data.entities().values().removeIf(VirtualEntity::isRemoved);
	}

	static void clear(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		var data = data(level);
		data.entities().values().forEach(VirtualEntity::remove);
		data.mirrors().values().forEach(VirtualEntity::remove);
		level.removeData(LcAttachmentTypes.VIRTUAL_ENTITIES);
	}
}
