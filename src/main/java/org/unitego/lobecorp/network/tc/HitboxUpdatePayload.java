package org.unitego.lobecorp.network.tc;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.hitbox.HitboxSnapshot;

import static org.unitego.lobecorp.Lobecorp.id;

public record HitboxUpdatePayload(ResourceKey<Level> dimension, HitboxSnapshot snapshot) implements IToClientPayload {
	/// 判断框逐 tick 更新载荷类型。
	public static final CustomPacketPayload.Type<HitboxUpdatePayload> TYPE =
			new CustomPacketPayload.Type<>(id("hitbox_update"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HitboxUpdatePayload> STREAM_CODEC =
			StreamCodec.composite(ResourceKey.streamCodec(Registries.DIMENSION), HitboxUpdatePayload::dimension,
					HitboxSnapshot.STREAM_CODEC, HitboxUpdatePayload::snapshot, HitboxUpdatePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		var level = player.level();
		if (level.dimension().equals(dimension)) {
			level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).upsertClient(snapshot, level.getGameTime());
		}
	}
}
