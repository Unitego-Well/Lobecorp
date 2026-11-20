package org.unitego.lobecorp.network.tc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.WarpAnchorRiftPlayback;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.component.WarpAnchor;
import org.unitego.lobecorp.world.item.tool.WarpAnchorItem;

import java.util.UUID;

@NullMarked
public record WarpAnchorRiftPayload(ResourceKey<Level> dimension, UUID owner, Vec3 origin, Phase phase, long tick)
		implements IToClientPayload {
	public enum Phase {OPEN, CANCEL, TRANSFER}

	public static final Type<WarpAnchorRiftPayload> TYPE = new Type<>(Lobecorp.id("warp_anchor_rift"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WarpAnchorRiftPayload> STREAM_CODEC =
			StreamCodec.ofMember(WarpAnchorRiftPayload::write, WarpAnchorRiftPayload::read);

	public static void broadcast(ServerPlayer player, WarpAnchor data, Phase phase) {
		data.chargeOrigin().ifPresent(source -> source.location().ifPresent(location -> {
			var departure = player.level().getServer().getLevel(source.dimension());
			if (departure != null) {
				var pos = location.position();
				PacketDistributor.sendToPlayersTrackingChunk(departure, ChunkPos.containing(BlockPos.containing(pos)),
						new WarpAnchorRiftPayload(source.dimension(), player.getUUID(), pos, phase, departure.getGameTime()));
			}
		}));
	}

	public static void syncTracking(ServerPlayer viewer, ServerPlayer user) {
		if (!user.isUsingItem() || !(user.getUseItem().getItem() instanceof WarpAnchorItem)) {
			return;
		}
		var data = user.getUseItem().getOrDefault(LcDataComponents.WARP_ANCHOR.get(), WarpAnchor.EMPTY);
		data.chargeOrigin().ifPresent(source -> source.location().ifPresent(location ->
				PacketDistributor.sendToPlayer(viewer, new WarpAnchorRiftPayload(source.dimension(), user.getUUID(),
						location.position(), Phase.OPEN, user.level().getGameTime() - user.getTicksUsingItem()))));
	}

	private void write(RegistryFriendlyByteBuf buffer) {
		ResourceKey.streamCodec(Registries.DIMENSION).encode(buffer, dimension);
		UUIDUtil.STREAM_CODEC.encode(buffer, owner);
		Vec3.STREAM_CODEC.encode(buffer, origin);
		buffer.writeEnum(phase);
		buffer.writeVarLong(tick);
	}

	private static WarpAnchorRiftPayload read(RegistryFriendlyByteBuf buffer) {
		return new WarpAnchorRiftPayload(ResourceKey.streamCodec(Registries.DIMENSION).decode(buffer),
				UUIDUtil.STREAM_CODEC.decode(buffer), Vec3.STREAM_CODEC.decode(buffer), buffer.readEnum(Phase.class), buffer.readVarLong());
	}

	@Override
	public Type<WarpAnchorRiftPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		var level = player.level();
		if (level.dimension() == dimension) {
			WarpAnchorRiftPlayback.receive(level, this);
		}
	}
}
