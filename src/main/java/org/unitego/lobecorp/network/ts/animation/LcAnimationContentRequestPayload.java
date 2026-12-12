package org.unitego.lobecorp.network.ts.animation;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.animation.LcAnimationSync;
import org.unitego.lobecorp.network.ts.IToServerPayload;

import java.util.UUID;
import java.util.Optional;

public record LcAnimationContentRequestPayload(UUID instanceId, String version, Optional<UUID> attachmentId) implements IToServerPayload {
	public static final Type<LcAnimationContentRequestPayload> TYPE = new Type<>(Lobecorp.id("animation_content_request"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LcAnimationContentRequestPayload> STREAM_CODEC =
			StreamCodec.composite(UUIDUtil.STREAM_CODEC, LcAnimationContentRequestPayload::instanceId,
					ByteBufCodecs.stringUtf8(64), LcAnimationContentRequestPayload::version,
					ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), LcAnimationContentRequestPayload::attachmentId,
					LcAnimationContentRequestPayload::new);

	public LcAnimationContentRequestPayload(UUID instanceId, String version) {
		this(instanceId, version, Optional.empty());
	}

	@Override
	public Type<LcAnimationContentRequestPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		if (attachmentId.isPresent()) {
			LcAnimationSync.resendAttachment(player, instanceId, version, attachmentId.orElseThrow());
		} else {
			LcAnimationSync.resendContent(player, instanceId, version);
		}
	}
}
