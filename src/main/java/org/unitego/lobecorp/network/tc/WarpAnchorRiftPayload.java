package org.unitego.lobecorp.network.tc;

import org.unitego.lobecorp.network.LcWireEnums;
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
import java.util.Map;
import java.util.WeakHashMap;

@NullMarked
public record WarpAnchorRiftPayload(ResourceKey<Level> dimension, UUID owner, Vec3 origin, Phase phase, long tick, long generation)
		implements IToClientPayload {
	public enum Phase {OPEN, CANCEL, TRANSFER}
	private static final Map<ServerPlayer, Charge> CHARGES = new WeakHashMap<>();

	private static final class Charge {
		private final WarpAnchor data;
		private final WarpAnchorRiftPayload open;

		private Charge(WarpAnchor data, WarpAnchorRiftPayload open) {
			this.data = data;
			this.open = open;
		}
	}
	private static long nextGeneration;

	public static final Type<WarpAnchorRiftPayload> TYPE = new Type<>(Lobecorp.id("warp_anchor_rift"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WarpAnchorRiftPayload> STREAM_CODEC =
			StreamCodec.ofMember(WarpAnchorRiftPayload::write, WarpAnchorRiftPayload::read);

	public static void broadcast(ServerPlayer player, WarpAnchor data, Phase phase) {
		data.chargeOrigin().ifPresent(source -> source.location().ifPresent(location -> {
			var departure = player.level().getServer().getLevel(source.dimension());
			if (departure != null) {
				var pos = location.position();
				var charge = phase == Phase.OPEN ? null : CHARGES.get(player);
				if (phase != Phase.OPEN && (charge == null || charge.data != data)) {
					return;
				}
				var payload = new WarpAnchorRiftPayload(source.dimension(), player.getUUID(), pos, phase,
						departure.getGameTime(), charge == null ? ++nextGeneration : charge.open.generation());
				if (phase == Phase.OPEN) {
					CHARGES.put(player, new Charge(data, payload));
				} else {
					CHARGES.remove(player);
				}
				PacketDistributor.sendToPlayersTrackingChunk(departure, ChunkPos.containing(BlockPos.containing(pos)), payload);
			}
		}));
	}

	public static void syncTracking(ServerPlayer viewer, ServerPlayer user) {
		var open = CHARGES.get(user);
		if (open != null && user.isUsingItem() && user.getUseItem().getItem() instanceof WarpAnchorItem) {
			PacketDistributor.sendToPlayer(viewer, open.open);
		}
	}

	private void write(RegistryFriendlyByteBuf buffer) {
		ResourceKey.streamCodec(Registries.DIMENSION).encode(buffer, dimension);
		UUIDUtil.STREAM_CODEC.encode(buffer, owner);
		Vec3.STREAM_CODEC.encode(buffer, origin);
		LcWireEnums.RIFT_PHASE.write(buffer, phase);
		buffer.writeVarLong(tick);
		buffer.writeVarLong(generation);
	}

	private static WarpAnchorRiftPayload read(RegistryFriendlyByteBuf buffer) {
		return new WarpAnchorRiftPayload(ResourceKey.streamCodec(Registries.DIMENSION).decode(buffer),
				UUIDUtil.STREAM_CODEC.decode(buffer), Vec3.STREAM_CODEC.decode(buffer), LcWireEnums.RIFT_PHASE.read(buffer), buffer.readVarLong(), buffer.readVarLong());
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
