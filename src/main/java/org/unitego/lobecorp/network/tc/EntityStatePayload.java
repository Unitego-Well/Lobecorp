package org.unitego.lobecorp.network.tc;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.state.EntityStateSnapshot;
import org.unitego.lobecorp.world.entity.state.EntityStateSync;

public record EntityStatePayload(EntityStateSnapshot snapshot) implements IToClientPayload {
	public static final CustomPacketPayload.Type<EntityStatePayload> TYPE =
			new CustomPacketPayload.Type<>(Lobecorp.id("entity_state"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EntityStatePayload> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public @NonNull EntityStatePayload decode(@NonNull RegistryFriendlyByteBuf buffer) {
			return new EntityStatePayload(EntityStateSync.read(buffer));
		}

		@Override
		public void encode(@NonNull RegistryFriendlyByteBuf buffer, @NonNull EntityStatePayload payload) {
			EntityStateSync.write(buffer, payload.snapshot());
		}
	};

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, AbstractClientPlayer player) {
		EntityStateSync.apply(player.level(), snapshot);
	}
}
