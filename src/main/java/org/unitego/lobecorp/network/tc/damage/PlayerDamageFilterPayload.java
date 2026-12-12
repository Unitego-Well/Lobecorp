package org.unitego.lobecorp.network.tc.damage;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.client.hud.filter.DamageFilter;
import org.unitego.lobecorp.network.tc.IToClientPayload;

import java.util.UUID;

/// 仅通知受击玩家一次已结算的伤害类型，包含纯精神／灵魂伤害。
public record PlayerDamageFilterPayload(ResourceKey<Level> dimension, UUID target,
                                        int damageType) implements IToClientPayload {
	public static final Type<PlayerDamageFilterPayload> TYPE = new Type<>(Lobecorp.id("player_damage_filter"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlayerDamageFilterPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), PlayerDamageFilterPayload::dimension,
			UUIDUtil.STREAM_CODEC, PlayerDamageFilterPayload::target,
			ByteBufCodecs.VAR_INT, PlayerDamageFilterPayload::damageType, PlayerDamageFilterPayload::new);

	public static void send(LivingEntity entity, LcDamageType damageType) {
		if (entity instanceof ServerPlayer player) {
			PacketDistributor.sendToPlayer(player, new PlayerDamageFilterPayload(
					player.level().dimension(), player.getUUID(), damageType.wireId()));
		}
	}

	@Override
	public @NonNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.getUUID().equals(target) && player.level().dimension().equals(dimension)) {
			var type = LcDamageType.byWireId(damageType);
			if (type != null) {
				DamageFilter.INSTANCE.receiveHit(type.filterMask());
			}
		}
	}
}
