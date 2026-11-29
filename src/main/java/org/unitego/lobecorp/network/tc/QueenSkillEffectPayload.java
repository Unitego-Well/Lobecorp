package org.unitego.lobecorp.network.tc;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.runtime.QueenSkillEffects;

/// 服务端通知客户端在指定世界坐标播放憎恶皇后 Photon 特效与镜头冲击反馈。
public class QueenSkillEffectPayload implements IToClientPayload {
	public static final Type<QueenSkillEffectPayload> TYPE = new Type<>(Lobecorp.id("queen_skill_effect"));
	public static final StreamCodec<RegistryFriendlyByteBuf, QueenSkillEffectPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), QueenSkillEffectPayload::dimension,
			ByteBufCodecs.VAR_INT, QueenSkillEffectPayload::kindOrdinal,
			Vec3.STREAM_CODEC, QueenSkillEffectPayload::position,
			ByteBufCodecs.FLOAT, QueenSkillEffectPayload::yawDegrees,
			ByteBufCodecs.FLOAT, QueenSkillEffectPayload::scale,
			QueenSkillEffectPayload::new);
	private static final double BROADCAST_RADIUS = 96.0;

	private final ResourceKey<Level> dimension;
	private final int kindOrdinal;
	private final Vec3 position;
	private final float yawDegrees;
	private final float scale;

	public QueenSkillEffectPayload(ResourceKey<Level> dimension, Kind kind, Vec3 position, float yawDegrees, float scale) {
		this(dimension, kind.wireId, position, yawDegrees, scale);
	}

	private QueenSkillEffectPayload(ResourceKey<Level> dimension, int kindOrdinal, Vec3 position, float yawDegrees, float scale) {
		this.dimension = dimension;
		this.kindOrdinal = kindOrdinal;
		this.position = position;
		this.yawDegrees = yawDegrees;
		this.scale = scale;
	}

	public static void send(ServerLevel level, Kind kind, Vec3 position, float yawDegrees, float scale) {
		PacketDistributor.sendToPlayersNear(level, null, position.x, position.y, position.z, BROADCAST_RADIUS,
				new QueenSkillEffectPayload(level.dimension(), kind, position, yawDegrees, scale));
	}

	public static void send(ServerLevel level, Kind kind, Vec3 position) {
		send(level, kind, position, 0.0F, 1.0F);
	}

	public ResourceKey<Level> dimension() {
		return dimension;
	}

	public int kindOrdinal() {
		return kindOrdinal;
	}

	public Vec3 position() {
		return position;
	}

	public float yawDegrees() {
		return yawDegrees;
	}

	public float scale() {
		return scale;
	}

	@Override
	public Type<QueenSkillEffectPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.level() instanceof ClientLevel level && level.dimension() == dimension) {
			for (var kind : Kind.values()) {
				if (kindOrdinal == kind.wireId) {
					QueenSkillEffects.triggerWorldEffect(level, kind, position, yawDegrees, scale);
					return;
				}
			}
		}
	}

	public enum Kind {
		ARCANA_CAST(0),
		ASTRAL_STEP(1),
		REPEL_NOVA(2),
		RETRIBUTION_PILLAR(3),
		STARFALL_CANOPY(4),
		PHASE_CORROSION(5),
		HATRED_RUPTURE(6),
		SERPENT_TAIL_WHIP(7),
		CONVERGENT_BURST_SHAKE(8);

		private final int wireId;

		Kind(int wireId) {
			this.wireId = wireId;
		}
	}
}
