package org.unitego.lobecorp.network.ts.item;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.network.ts.IToServerPayload;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

import java.util.UUID;

public record ItemOperationPayload(InteractionHand hand, ItemOperation operation,
                                   ItemOperationPhase phase, long sequence, long inputId,
                                   UUID source, int slot, boolean shift, boolean forward, float pitch,
                                   float yaw) implements IToServerPayload {
	public static final Type<ItemOperationPayload> TYPE = new Type<>(Lobecorp.id("item_operation"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ItemOperationPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				buffer.writeEnum(value.hand);
				buffer.writeEnum(value.operation);
				buffer.writeEnum(value.phase);
				buffer.writeVarLong(value.sequence);
				buffer.writeVarLong(value.inputId);
				buffer.writeUUID(value.source);
				buffer.writeVarInt(value.slot);
				buffer.writeBoolean(value.shift);
				buffer.writeBoolean(value.forward);
				buffer.writeFloat(value.pitch);
				buffer.writeFloat(value.yaw);
			}, buffer -> new ItemOperationPayload(buffer.readEnum(InteractionHand.class),
					buffer.readEnum(ItemOperation.class), buffer.readEnum(ItemOperationPhase.class), buffer.readVarLong(),
					buffer.readVarLong(), buffer.readUUID(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean(),
					buffer.readFloat(), buffer.readFloat()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		ItemOperations.enqueue(player, this);
	}
}
