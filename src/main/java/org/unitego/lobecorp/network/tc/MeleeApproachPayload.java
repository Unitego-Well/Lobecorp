package org.unitego.lobecorp.network.tc;

import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.skill.MeleeApproachUtil;

public record MeleeApproachPayload(double horizontalX, double horizontalZ) implements IToClientPayload {
	public static final Type<MeleeApproachPayload> TYPE = new Type<>(Lobecorp.id("melee_approach"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MeleeApproachPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				buffer.writeDouble(value.horizontalX);
				buffer.writeDouble(value.horizontalZ);
			}, buffer -> new MeleeApproachPayload(buffer.readDouble(), buffer.readDouble()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		MeleeApproachUtil.queue(player, horizontalX, horizontalZ);
	}
}
