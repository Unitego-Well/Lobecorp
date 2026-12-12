package org.unitego.lobecorp.network.tc.damage;

import io.netty.handler.codec.DecoderException;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.client.particle.screen.ScreenParticles;
import org.unitego.lobecorp.network.tc.IToClientPayload;

import java.util.Optional;
import java.util.UUID;

import static org.unitego.lobecorp.Lobecorp.id;

/// 一次已结算伤害的不可变快照；最大生命值取自此次服务端伤害结算，位置冻结在发生世界。
public record DamageParticlePayload(ResourceKey<Level> dimension, UUID target, Optional<UUID> attacker,
                                    Identifier damageType, Vec3 position, float amount, float maxHealth,
                                    boolean melee, int feedbackKind, int damageChannel, long gameTick) implements IToClientPayload {
	public static final int DAMAGE = 0, SHIELD = 1, RECOVERY = 2, RECOVERY_SPIRIT = 3,
			RECOVERY_SOUL = 4, DAMAGE_SPIRIT = 5, DAMAGE_SOUL = 6, RATIONALITY_LOSS = 7;
	public static final Type<DamageParticlePayload> TYPE = new Type<>(id("damage_particle"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DamageParticlePayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), DamageParticlePayload::dimension,
			UUIDUtil.STREAM_CODEC, DamageParticlePayload::target,
			UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional), DamageParticlePayload::attacker,
			Identifier.STREAM_CODEC, DamageParticlePayload::damageType,
			Vec3.STREAM_CODEC, DamageParticlePayload::position,
			ByteBufCodecs.FLOAT, DamageParticlePayload::amount,
			ByteBufCodecs.FLOAT, DamageParticlePayload::maxHealth,
			ByteBufCodecs.VAR_INT, payload -> payload.feedbackKind() << 1 | (payload.melee() ? 1 : 0),
			ByteBufCodecs.VAR_INT, DamageParticlePayload::damageChannel,
			ByteBufCodecs.VAR_LONG, DamageParticlePayload::gameTick,
			(dimension, target, attacker, damageType, position, amount, maxHealth, presentation, channel, gameTick) ->
					new DamageParticlePayload(dimension, target, attacker, damageType, position, amount, maxHealth,
							(presentation & 1) != 0, presentation >>> 1, decodeChannel(channel), gameTick));

	private static int decodeChannel(int channel) {
		if (channel != LcDamageType.NO_CHANNEL && LcDamageType.byWireId(channel) == null) {
			throw new DecoderException("Invalid damage particle channel: " + channel);
		}
		return channel;
	}

	public DamageParticlePayload(ResourceKey<Level> dimension, UUID target, Optional<UUID> attacker,
	                             Identifier damageType, Vec3 position, float amount, float maxHealth,
	                             boolean melee, int feedbackKind, int damageChannel) {
		this(dimension, target, attacker, damageType, position, amount, maxHealth, melee, feedbackKind, damageChannel, -1);
	}

	public DamageParticlePayload(ResourceKey<Level> dimension, UUID target, Optional<UUID> attacker,
	                             Identifier damageType, Vec3 position, float amount, float maxHealth,
	                             boolean melee, int feedbackKind) {
		this(dimension, target, attacker, damageType, position, amount, maxHealth, melee, feedbackKind, -1);
	}

	public DamageParticlePayload(ResourceKey<Level> dimension, UUID target, Optional<UUID> attacker,
	                             Identifier damageType, Vec3 position, float amount, float maxHealth, boolean melee) {
		this(dimension, target, attacker, damageType, position, amount, maxHealth, melee, DAMAGE, -1);
	}

	@Override
	public @NonNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		ScreenParticles.receive(this);
	}
}
