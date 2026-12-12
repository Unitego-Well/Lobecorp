package org.unitego.lobecorp.network.tc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.QueenCalloutPlayback;

@NullMarked
public record QueenCalloutPayload(int entityId, int poolId) implements IToClientPayload {
	public static final Type<QueenCalloutPayload> TYPE = new Type<>(Lobecorp.id("queen_callout"));
	public static final StreamCodec<RegistryFriendlyByteBuf, QueenCalloutPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, QueenCalloutPayload::entityId,
			ByteBufCodecs.VAR_INT, QueenCalloutPayload::poolId,
			QueenCalloutPayload::new);

	@Override
	public Type<QueenCalloutPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		QueenCalloutPlayback.play(player, entityId, poolId);
	}
}
