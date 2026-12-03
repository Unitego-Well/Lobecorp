package org.unitego.lobecorp.network.ts.containment;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.containment.ContainmentSync;
import org.unitego.lobecorp.network.ts.IToServerPayload;

import java.util.UUID;

public record ContainmentStationActionPayload(UUID session, int revision, int action, long argument) implements IToServerPayload {
	public static final int CHECK = -3;
	public static final int OVERVIEW = -4;
	public static final int EXTRACTION = -5;
	public static final Type<ContainmentStationActionPayload> TYPE = new Type<>(Lobecorp.id("containment_station_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ContainmentStationActionPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, ContainmentStationActionPayload::session,
			ByteBufCodecs.VAR_INT, ContainmentStationActionPayload::revision,
			ByteBufCodecs.VAR_INT, ContainmentStationActionPayload::action,
			ByteBufCodecs.VAR_LONG, ContainmentStationActionPayload::argument,
			ContainmentStationActionPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		ContainmentSync.action(player, this);
	}
}
