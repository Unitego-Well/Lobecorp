package org.unitego.lobecorp.network.tc;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

public record HitboxRemovePayload(ResourceKey<Level> dimension, int id) implements IToClientPayload {
	/// 判断框移除载荷类型。
	public static final CustomPacketPayload.Type<HitboxRemovePayload> TYPE =
			new CustomPacketPayload.Type<>(Lobecorp.id("hitbox_remove"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HitboxRemovePayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), HitboxRemovePayload::dimension,
			ByteBufCodecs.VAR_INT, HitboxRemovePayload::id, HitboxRemovePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		var level = player.level();
		if (level.dimension().equals(dimension)) {
			level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).removeClient(id);
		}
	}
}
