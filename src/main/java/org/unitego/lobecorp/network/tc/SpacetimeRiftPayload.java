package org.unitego.lobecorp.network.tc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.SpacetimeRiftPlayback;

/// 一次方块锚定的播放请求。后续释放复用 Photon 的 section block release。
@NullMarked
public record SpacetimeRiftPayload(ResourceKey<Level> dimension, BlockPos pos, int openTicks, int holdTicks,
                                   int closeTicks) implements IToClientPayload {
	public static final Type<SpacetimeRiftPayload> TYPE = new Type<>(Lobecorp.id("spacetime_rift"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SpacetimeRiftPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), SpacetimeRiftPayload::dimension,
			BlockPos.STREAM_CODEC, SpacetimeRiftPayload::pos,
			ByteBufCodecs.VAR_INT, SpacetimeRiftPayload::openTicks,
			ByteBufCodecs.VAR_INT, SpacetimeRiftPayload::holdTicks,
			ByteBufCodecs.VAR_INT, SpacetimeRiftPayload::closeTicks, SpacetimeRiftPayload::new);

	public SpacetimeRiftPayload {
		if (!(openTicks == -1 && holdTicks == -1 && closeTicks == -1)
				&& (openTicks < 0 || holdTicks < -1 || closeTicks < 0)) {
			throw new IllegalArgumentException("无效的时空裂缝开合时长");
		}
		pos = pos.immutable();
	}

	public boolean usesAssetTiming() {
		return openTicks == -1;
	}

	public static void play(ServerLevel level, BlockPos pos) {
		play(level, pos, -1, -1, -1);
	}

	public static void play(ServerLevel level, BlockPos pos, int openTicks, int holdTicks, int closeTicks) {
		PacketDistributor.sendToPlayersTrackingChunk(level, ChunkPos.containing(pos),
				new SpacetimeRiftPayload(level.dimension(), pos, openTicks, holdTicks, closeTicks));
	}

	@Override
	public Type<SpacetimeRiftPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		var level = player.level();
		if (level.dimension() == dimension) {
			SpacetimeRiftPlayback.play(level, this);
		}
	}
}
