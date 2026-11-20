package org.unitego.lobecorp.network.ts.animation;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.animation.LcAnimationSync;
import org.unitego.lobecorp.network.ts.IToServerPayload;

import java.util.UUID;

public record LcAnimationContentRequestPayload(UUID instanceId) implements IToServerPayload {
	public static final Type<LcAnimationContentRequestPayload> TYPE = new Type<>(Lobecorp.id("animation_content_request"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LcAnimationContentRequestPayload> STREAM_CODEC =
			UUIDUtil.STREAM_CODEC.map(LcAnimationContentRequestPayload::new, LcAnimationContentRequestPayload::instanceId).cast();

	@Override
	public Type<LcAnimationContentRequestPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		LcAnimationSync.resendContent(player, instanceId);
	}
}
