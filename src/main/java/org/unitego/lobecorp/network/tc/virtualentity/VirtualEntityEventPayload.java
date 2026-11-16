package org.unitego.lobecorp.network.tc.virtualentity;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.client.virtualentity.VirtualEntityRenderers;

public record VirtualEntityEventPayload(Identifier dimension, Identifier typeId, long sequence,
                                        long entityId, Vec3 position, int event,
                                        long expiresAt) implements IToClientPayload {
	public static final Type<VirtualEntityEventPayload> TYPE = new Type<>(Lobecorp.id("virtual_entity_event"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VirtualEntityEventPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				Identifier.STREAM_CODEC.encode(buffer, value.dimension);
				Identifier.STREAM_CODEC.encode(buffer, value.typeId);
				buffer.writeVarLong(value.sequence);
				buffer.writeVarLong(value.entityId);
				buffer.writeDouble(value.position.x);
				buffer.writeDouble(value.position.y);
				buffer.writeDouble(value.position.z);
				buffer.writeVarInt(value.event);
				buffer.writeVarLong(value.expiresAt);
			}, buffer -> new VirtualEntityEventPayload(Identifier.STREAM_CODEC.decode(buffer),
					Identifier.STREAM_CODEC.decode(buffer), buffer.readVarLong(), buffer.readVarLong(),
					new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readVarInt(), buffer.readVarLong()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, AbstractClientPlayer player) {
		if (!player.level().dimension().identifier().equals(dimension) || player.level().getGameTime() > expiresAt
				|| !player.level().hasChunkAt(BlockPos.containing(position))) {
			return;
		}
		var data = VirtualEntities.data(player.level());
		if (!data.acceptEvent(sequence)) {
			return;
		}
		var type = LcRegistries.VIRTUAL_ENTITY_TYPE.getValue(typeId);
		if (type == null) {
			return;
		}
		VirtualEntityRenderers.renderer(type).onEvent(player.level(), entityId, position, event);
	}
}
