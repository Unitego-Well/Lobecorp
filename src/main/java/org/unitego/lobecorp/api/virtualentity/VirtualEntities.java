package org.unitego.lobecorp.api.virtualentity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntityEventPayload;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntitySync;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHost;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.Objects;
import java.util.List;
import org.jspecify.annotations.Nullable;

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
			var payload = new VirtualEntityEventPayload(level.dimension().identifier(),
					Objects.requireNonNull(LcRegistries.VIRTUAL_ENTITY_TYPE.getKey(entity.type())),
					data(level).allocateEvent(), entity.id(), position, event, level.getGameTime() + lifetimeTicks);
			for (var player : level.players()) {
				if (VirtualEntitySync.trackedBy(player, entity)) {
					PacketDistributor.sendToPlayer(player, payload);
				}
			}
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
		if (!data.accepts(entity)) {
			entity.remove();
			return entity;
		}

		entity.attach(data.allocate(), false, entity.level().getGameTime());
		data.add(entity);
		if (!entity.isRemoved()) {
			try {
				entity.added();
			} catch (RuntimeException | Error failure) {
				entity.remove();
				throw failure;
			}
		}
		return entity;
	}

	static <T extends VirtualEntity> T add(T entity, IVirtualEntityHost host) {
		entity.mount(host);
		return add(entity);
	}

	static @Nullable VirtualEntity find(Level level, long id, boolean mirror) {
		return level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES) ? data(level).find(id, mirror) : null;
	}

	static List<VirtualEntity> attachedTo(Entity host) {
		return host.level().hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)
				? data(host.level()).forHost(IVirtualEntityHost.entity(host)) : List.of();
	}

	static void unload(Entity host) {
		if (host.level().hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			data(host.level()).removeHost(IVirtualEntityHost.entity(host));
		}
	}

	static void unload(Level level, ChunkPos chunk) {
		if (level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			data(level).removeChunk(chunk);
		}
	}

	static void removed(VirtualEntity entity) {
		try {
			if (entity.level().hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
				var data = data(entity.level());
				data.removeHost(IVirtualEntityHost.parent(entity));
				data.unindex(entity);
			}
		} finally {
			LcAttachments.releaseTarget(entity);
		}
	}

	static void moved(VirtualEntity entity) {
		if (!entity.isMirror() && entity.isAvailable()
				&& entity.level().hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			data(entity.level()).updateChunk(entity);
		}
	}

	static void removeForSkillRuntime(EntitySkillRuntime<?> runtime) {
		var level = runtime.owner().level();
		if (level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			for (var entity : data(level).all()) {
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
			data.removeUnloadedChunks(level);
			for (var entity : data.entities().values()) {
				if (entity.isRemoved()) {
					continue;
				}
				if (!data.accepts(entity)) {
					entity.remove();
				} else if ((!entity.isExpired() || entity.ageTicks() == entity.lifetimeTicks()) && entity.needsTick()) {
					entity.tick();
					if (!data.accepts(entity)) {
						entity.remove();
					}
				}
				data.updateChunk(entity);
			}
		} finally {
			data.endTick();
		}
		if (level.isClientSide()) {
			for (var entity : data.mirrors().values()) {
				if (!entity.isRemoved() && entity.host().isAvailable(entity)
						&& entity instanceof DynamicVirtualEntity moving) {
					moving.predictMotion();
				}
			}
		}
	}

	static void updateAttachments(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}

		var data = data(level);
		for (var entity : data.entities().values()) {
			if (!entity.isRemoved() && entity.host().isAvailable(entity)) {
				entity.updateMountTransform();
				data.updateChunk(entity);
			}
		}
		for (var entity : data.mirrors().values()) {
			if (!entity.isRemoved() && entity.host().isAvailable(entity)) {
				entity.updateMountTransform();
			}
		}
	}

	static void finishTick(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		var data = data(level);
		data.beginTick();
		try {
			for (var entity : data.entities().values()) {
				if (!entity.isRemoved() && (entity.isExpired() || !data.accepts(entity))) {
					entity.remove();
				}
			}
		} finally {
			data.endTick();
		}
		if (level instanceof ServerLevel server) {
			VirtualEntitySync.send(server, data);
		}
		data.entities().values().removeIf(VirtualEntity::isRemoved);
		for (var entity : data.mirrors().values()) {
			if (!entity.isRemoved() && entity.isExpired()) {
				entity.remove();
			}
		}
		data.mirrors().values().removeIf(VirtualEntity::isRemoved);
	}

	static void clear(Level level) {
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		data(level).clear();
		level.removeData(LcAttachmentTypes.VIRTUAL_ENTITIES);
	}
}
