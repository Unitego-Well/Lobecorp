package org.unitego.lobecorp.world.entity.state;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.network.tc.EntityStatePayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class EntityStateSync {
	private EntityStateSync() {
	}

	public static void send(LivingEntity entity, EntityStateAttachment attachment) {
		if (entity.level().isClientSide()) {
			return;
		}
		var entries = new LinkedHashMap<Identifier, Map<UUID, Object>>();
		attachment.stacks().forEach((id, stack) ->
				entries.put(id, new LinkedHashMap<>(stack.entries())));
		PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity,
				new EntityStatePayload(new EntityStateSnapshot(entity.getId(), attachment.revision(), entries)));
	}

	public static void sendBaseline(ServerPlayer receiver, LivingEntity target) {
		if (receiver.level() != target.level()) {
			return;
		}
		var attachment = target.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
		if (attachment == null) {
			return;
		}
		var entries = new LinkedHashMap<Identifier, Map<UUID, Object>>();
		attachment.stacks().forEach((id, stack) -> entries.put(id, new LinkedHashMap<>(stack.entries())));
		PacketDistributor.sendToPlayer(receiver,
				new EntityStatePayload(new EntityStateSnapshot(target.getId(), attachment.revision(), entries)));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void write(RegistryFriendlyByteBuf buffer, EntityStateSnapshot snapshot) {
		buffer.writeVarInt(snapshot.entityId());
		buffer.writeVarLong(snapshot.revision());
		buffer.writeVarInt(snapshot.entries().size());
		snapshot.entries().forEach((typeId, values) -> {
			Identifier.STREAM_CODEC.encode(buffer, typeId);
			buffer.writeVarInt(values.size());
			var type = EntityStateTypes.get(typeId);
			if (type == null) {
				throw new IllegalStateException("Unknown entity state type: " + typeId);
			}
			values.forEach((handle, value) -> {
				buffer.writeUUID(handle);
				ByteBufCodecs.fromCodecWithRegistries(type.codec()).encode(buffer, value);
			});
		});
	}

	public static EntityStateSnapshot read(RegistryFriendlyByteBuf buffer) {
		int entityId = buffer.readVarInt();
		long revision = buffer.readVarLong();
		var entries = new LinkedHashMap<Identifier, Map<UUID, Object>>();
		int typeCount = buffer.readVarInt();
		for (int index = 0; index < typeCount; index++) {
			var typeId = Identifier.STREAM_CODEC.decode(buffer);
			var type = EntityStateTypes.get(typeId);
			if (type == null) {
				throw new IllegalStateException("Unknown entity state type: " + typeId);
			}
			int count = buffer.readVarInt();
			var values = new LinkedHashMap<UUID, Object>();
			for (int valueIndex = 0; valueIndex < count; valueIndex++) {
				values.put(buffer.readUUID(), ByteBufCodecs.fromCodecWithRegistries(type.codec()).decode(buffer));
			}
			entries.put(typeId, values);
		}
		return new EntityStateSnapshot(entityId, revision, entries);
	}

	public static void apply(Level level, EntityStateSnapshot snapshot) {
		if (!(level.getEntity(snapshot.entityId()) instanceof LivingEntity entity)) {
			return;
		}
		var attachment = entity.getData(LcAttachmentTypes.ENTITY_STATES);
		if (snapshot.revision() < attachment.revision()) {
			return;
		}
		float previousBodyYaw = EntityStateTypes.LOCK_BODY_YAW.resolve(entity);
		attachment.beginSnapshot(snapshot.revision());
		snapshot.entries().forEach((typeId, values) -> {
			var type = EntityStateTypes.get(typeId);
			if (type == null) {
				return;
			}
			var stack = attachment.getOrCreate(type);
			values.forEach((handle, value) -> stack.restore(handle, value));
		});

		if (Float.isFinite(previousBodyYaw) && Float.isNaN(EntityStateTypes.LOCK_BODY_YAW.resolve(entity))) {
			// 让本地普通姿态接续锁定的最终朝向，头部和相机继续各自更新。
			entity.setYBodyRot(previousBodyYaw);
		}
	}
}
