package org.unitego.lobecorp.network.tc.containment;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.containment.ContainmentClient;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.util.List;
import java.util.UUID;

public record ContainmentStationPayload(UUID session, int revision, boolean open, boolean available,
                                        FacilityStations.Kind kind, Tab tab, List<Row> rows) implements IToClientPayload {
	public enum Tab { OVERVIEW, EXTRACTION }
	public static final int MAX_ROWS = 384;
	public static final Type<ContainmentStationPayload> TYPE = new Type<>(Lobecorp.id("containment_station"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ContainmentStationPayload> STREAM_CODEC =
			StreamCodec.of(ContainmentStationPayload::encode, ContainmentStationPayload::decode);
	private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS =
			Row.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ROWS));

	private static void encode(RegistryFriendlyByteBuf buffer, ContainmentStationPayload payload) {
		UUIDUtil.STREAM_CODEC.encode(buffer, payload.session());
		buffer.writeVarInt(payload.revision());
		buffer.writeBoolean(payload.open());
		buffer.writeBoolean(payload.available());
		LcWireEnums.STATION.write(buffer, payload.kind());
		LcWireEnums.STATION_TAB.write(buffer, payload.tab());
		ROWS.encode(buffer, payload.rows());
	}

	private static ContainmentStationPayload decode(RegistryFriendlyByteBuf buffer) {
		return new ContainmentStationPayload(UUIDUtil.STREAM_CODEC.decode(buffer), buffer.readVarInt(),
				buffer.readBoolean(), buffer.readBoolean(), LcWireEnums.STATION.read(buffer),
				LcWireEnums.STATION_TAB.read(buffer), ROWS.decode(buffer));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		ContainmentClient.station(context.connection(), player, this);
	}

	public record Row(Component text, int action, boolean input) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
				ComponentSerialization.STREAM_CODEC, Row::text,
				ByteBufCodecs.VAR_INT, Row::action,
				ByteBufCodecs.BOOL, Row::input,
				Row::new);
	}
}
