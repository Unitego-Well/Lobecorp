package org.unitego.lobecorp.network.tc;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;

public record ItemOperationResultPayload(long inputId, Result result) implements IToClientPayload {
	public static final Type<ItemOperationResultPayload> TYPE = new Type<>(Lobecorp.id("item_operation_result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ItemOperationResultPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				buffer.writeVarLong(value.inputId);
				buffer.writeEnum(value.result);
			}, buffer -> new ItemOperationResultPayload(buffer.readVarLong(), buffer.readEnum(Result.class)));

	public static void send(net.minecraft.world.entity.player.Player player, long inputId, Result result) {
		if (player instanceof ServerPlayer server && inputId > 0) {
			if (result == Result.REJECTED || result == Result.INVALIDATED || result == Result.WAITING) {
				org.unitego.lobecorp.util.entity.skill.EntitySkillDataSyncUtil.sendInitial(server, player);
			}
			PacketDistributor.sendToPlayer(server, new ItemOperationResultPayload(inputId, result));
		}
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, AbstractClientPlayer player) {
		org.unitego.lobecorp.client.item.equipment.ItemOperationResults.accept(context, this);
	}

	public enum Result {
		RECEIVED, ACCEPTED, WAITING, REJECTED, INVALIDATED
	}
}
