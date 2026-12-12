package org.unitego.lobecorp.network.ts.containment;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.ts.IToServerPayload;
import org.unitego.lobecorp.world.containment.work.WorkSessions;

import java.util.UUID;

public record ContainmentWorkInputPayload(UUID session, int opportunity) implements IToServerPayload {
	public static final Type<ContainmentWorkInputPayload> TYPE = new Type<>(Lobecorp.id("containment_work_input"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ContainmentWorkInputPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, ContainmentWorkInputPayload::session,
			ByteBufCodecs.VAR_INT, ContainmentWorkInputPayload::opportunity,
			ContainmentWorkInputPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		WorkSessions.interact(player, session, opportunity);
	}
}
