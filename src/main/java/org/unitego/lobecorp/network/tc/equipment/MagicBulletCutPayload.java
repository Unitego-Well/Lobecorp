package org.unitego.lobecorp.network.tc.equipment;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.render.pit.PitRendering;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.MagicBulletEffect;

public record MagicBulletCutPayload(ResourceKey<Level> dimension, BlockPos block, int entityId,
                                    Vec3 origin, Vec3 axis, long expiresAt) implements IToClientPayload {
	private static final int WALL_BLUE = 0xFF299DFF;
	public static final Type<MagicBulletCutPayload> TYPE = new Type<>(Lobecorp.id("magic_bullet_cut"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MagicBulletCutPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), MagicBulletCutPayload::dimension,
			BlockPos.STREAM_CODEC, MagicBulletCutPayload::block,
			ByteBufCodecs.VAR_INT, MagicBulletCutPayload::entityId,
			Vec3.STREAM_CODEC, MagicBulletCutPayload::origin,
			Vec3.STREAM_CODEC, MagicBulletCutPayload::axis,
			ByteBufCodecs.VAR_LONG, MagicBulletCutPayload::expiresAt,
			MagicBulletCutPayload::new);

	public static MagicBulletCutPayload block(ServerLevel level, BlockPos block, Vec3 origin, Vec3 axis) {
		return new MagicBulletCutPayload(level.dimension(), block.immutable(), 0, origin, axis,
				level.getGameTime() + MagicBulletEffect.CUT_LIFETIME);
	}

	public static MagicBulletCutPayload entity(ServerLevel level, LivingEntity entity, Vec3 contact, Vec3 axis) {
		float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
		return new MagicBulletCutPayload(level.dimension(), BlockPos.ZERO, entity.getId(),
				contact.subtract(entity.position()).yRot(yaw), axis.yRot(yaw),
				level.getGameTime() + MagicBulletEffect.CUT_LIFETIME);
	}

	@Override
	public Type<MagicBulletCutPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.level() instanceof ClientLevel level && level.dimension() == dimension && expiresAt > level.getGameTime()) {
			if (entityId == 0) {
				PitRendering.block(level, block, origin, axis, MagicBulletEffect.RADIUS, expiresAt, WALL_BLUE);
			} else {
				PitRendering.entity(entityId, origin, axis, MagicBulletEffect.RADIUS, expiresAt, WALL_BLUE);
			}
		}
	}
}
