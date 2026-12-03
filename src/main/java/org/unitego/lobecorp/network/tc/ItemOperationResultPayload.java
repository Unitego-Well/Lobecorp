package org.unitego.lobecorp.network.tc;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.operation.ItemOperationResults;
import org.unitego.lobecorp.util.entity.skill.EntitySkillDataSyncUtil;

public record ItemOperationResultPayload(long inputId, Result result) implements IToClientPayload {
	public static final Type<ItemOperationResultPayload> TYPE = new Type<>(Lobecorp.id("item_operation_result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ItemOperationResultPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				buffer.writeVarLong(value.inputId);
				LcWireEnums.ITEM_RESULT.write(buffer, value.result);
			}, buffer -> new ItemOperationResultPayload(buffer.readVarLong(), LcWireEnums.ITEM_RESULT.read(buffer)));

	public static void send(Player player, long inputId, Result result) {
		if (player instanceof ServerPlayer server && inputId > 0) {
			if (result == Result.REJECTED || result == Result.INVALIDATED || result == Result.WAITING) {
				EntitySkillDataSyncUtil.sendInitial(server, player);
			}
			PacketDistributor.sendToPlayer(server, new ItemOperationResultPayload(inputId, result));
		}
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		ItemOperationResults.accept(context, this);
	}

	public enum Result {
		RECEIVED, ACCEPTED, WAITING, REJECTED, INVALIDATED
	}
}
