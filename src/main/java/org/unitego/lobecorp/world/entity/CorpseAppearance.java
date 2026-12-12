package org.unitego.lobecorp.world.entity;

import com.mojang.datafixers.util.Pair;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/// 外观代理重用实体追踪时公开的渲染状态与装备。
record CorpseAppearance(EntityType<?> type, UUID uuid, ClientboundSetEntityDataPacket data,
                        @Nullable ClientboundSetEquipmentPacket equipment, float scale, byte[] spawnData) {
	static CorpseAppearance capture(Entity entity) {
		var values = entity.getEntityData().getNonDefaultValues();
		var synced = new ClientboundSetEntityDataPacket(0, values == null ? List.of() : List.copyOf(values));
		var slots = new ArrayList<Pair<EquipmentSlot, ItemStack>>();
		float scale = 1F;
		if (entity instanceof LivingEntity living) {
			scale = living.getScale();
			for (var slot : EquipmentSlot.values()) {
				var stack = living.getItemBySlot(slot);
				if (!stack.isEmpty()) {
					slots.add(Pair.of(slot, stack.copy()));
				}
			}
		}

		var equipment = slots.isEmpty() ? null : new ClientboundSetEquipmentPacket(0, slots);
		if (!(entity instanceof IEntityWithComplexSpawn complex)) {
			return new CorpseAppearance(entity.getType(), entity.getUUID(), synced, equipment, scale, new byte[0]);
		}

		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), entity.registryAccess());
		try {
			complex.writeSpawnData(buffer);
			var extra = new byte[buffer.readableBytes()];
			buffer.readBytes(extra);
			return new CorpseAppearance(entity.getType(), entity.getUUID(), synced, equipment, scale, extra);
		} finally {
			buffer.release();
		}
	}

	void write(RegistryFriendlyByteBuf buffer) {
		EntityType.STREAM_CODEC.encode(buffer, type);
		buffer.writeUUID(uuid);
		ClientboundSetEntityDataPacket.STREAM_CODEC.encode(buffer, data);
		buffer.writeBoolean(equipment != null);
		if (equipment != null) {
			ClientboundSetEquipmentPacket.STREAM_CODEC.encode(buffer, equipment);
		}
		buffer.writeFloat(scale);
		buffer.writeByteArray(spawnData);
	}

	static CorpseAppearance read(RegistryFriendlyByteBuf buffer) {
		var type = EntityType.STREAM_CODEC.decode(buffer);
		var uuid = buffer.readUUID();
		var data = ClientboundSetEntityDataPacket.STREAM_CODEC.decode(buffer);
		var equipment = buffer.readBoolean() ? ClientboundSetEquipmentPacket.STREAM_CODEC.decode(buffer) : null;
		return new CorpseAppearance(type, uuid, data, equipment, buffer.readFloat(), buffer.readByteArray());
	}

	@Nullable Entity create(Level level, Vec3 position, float yaw, float pitch) {
		var entity = type.create(level, EntitySpawnReason.LOAD);
		if (entity == null) {
			return null;
		}

		entity.absSnapTo(position.x, position.y, position.z, yaw, pitch);
		entity.setUUID(uuid);
		entity.setYHeadRot(yaw);
		entity.setYBodyRot(yaw);
		if (entity instanceof IEntityWithComplexSpawn complex) {
			var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(spawnData), level.registryAccess());
			try {
				complex.readSpawnData(buffer);
			} finally {
				buffer.release();
			}
		}
		entity.getEntityData().assignValues(data.packedItems());

		if (entity instanceof LivingEntity living) {
			var scaleAttribute = living.getAttribute(Attributes.SCALE);
			if (scaleAttribute != null) {
				scaleAttribute.setBaseValue(scale);
				living.refreshDimensions();
			}
			if (equipment != null) {
				for (var entry : equipment.getSlots()) {
					living.setItemSlot(entry.getFirst(), entry.getSecond());
				}
			}
		}

		return entity;
	}
}
