package org.unitego.lobecorp.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.hitbox.HitboxDebugSync;

public record HitboxDebugSubscriptionPayload(ResourceKey<Level> dimension, boolean enabled, int requestId) implements IToPayload {
	public static final Type<HitboxDebugSubscriptionPayload> TYPE = Lobecorp.type("hitbox_debug_subscription");
	public static final StreamCodec<RegistryFriendlyByteBuf, HitboxDebugSubscriptionPayload> STREAM_CODEC =
			StreamCodec.composite(ResourceKey.streamCodec(Registries.DIMENSION), HitboxDebugSubscriptionPayload::dimension,
					ByteBufCodecs.BOOL, HitboxDebugSubscriptionPayload::enabled,
					ByteBufCodecs.VAR_INT, HitboxDebugSubscriptionPayload::requestId, HitboxDebugSubscriptionPayload::new);

	@Override
	public Type<HitboxDebugSubscriptionPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context) {
		var player = context.player();
		if (player instanceof ServerPlayer serverPlayer) {
			HitboxDebugSync.subscribe(serverPlayer, this);
		}
	}
}
