package org.unitego.lobecorp.network.tc.containment;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.containment.ContainmentClient;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;

public record ContainmentWorkStatePayload(WorkSnapshot snapshot) implements IToClientPayload {
	public static final Type<ContainmentWorkStatePayload> TYPE = new Type<>(Lobecorp.id("containment_work_state"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ContainmentWorkStatePayload> STREAM_CODEC =
			StreamCodec.of(ContainmentWorkStatePayload::encode, ContainmentWorkStatePayload::decode);

	private static void encode(RegistryFriendlyByteBuf buffer, ContainmentWorkStatePayload payload) {
		var snapshot = payload.snapshot();
		UUIDUtil.STREAM_CODEC.encode(buffer, snapshot.sessionId());
		UUIDUtil.STREAM_CODEC.encode(buffer, snapshot.unitId());
		LcWireEnums.WORK.write(buffer, snapshot.workType());
		LcWireEnums.WORK_PHASE.write(buffer, snapshot.phase());
		buffer.writeVarInt(snapshot.positiveBoxes());
		buffer.writeVarInt(snapshot.negativeBoxes());
		buffer.writeVarInt(snapshot.totalBoxes());
		buffer.writeVarInt(snapshot.opportunity());
		ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buffer, snapshot.target());
		buffer.writeVarInt(snapshot.elapsedTicks());
		buffer.writeVarInt(snapshot.durationTicks());
		buffer.writeBoolean(snapshot.paused());
	}

	private static ContainmentWorkStatePayload decode(RegistryFriendlyByteBuf buffer) {
		return new ContainmentWorkStatePayload(new WorkSnapshot(
				UUIDUtil.STREAM_CODEC.decode(buffer), UUIDUtil.STREAM_CODEC.decode(buffer),
				LcWireEnums.WORK.read(buffer), LcWireEnums.WORK_PHASE.read(buffer),
				buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
				ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buffer),
				buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean()));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		ContainmentClient.applyWork(context.connection(), player, snapshot);
	}
}
