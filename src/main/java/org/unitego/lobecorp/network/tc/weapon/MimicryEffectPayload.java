package org.unitego.lobecorp.network.tc.weapon;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.weapon.MimicryCombatEffects;
import org.unitego.lobecorp.network.tc.IToClientPayload;

/// 服务端通知客户端播放拟态武器的命中、蓄满、格挡与推击特效。
public class MimicryEffectPayload implements IToClientPayload {
	public static final Type<MimicryEffectPayload> TYPE = new Type<>(Lobecorp.id("mimicry_effect"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MimicryEffectPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), MimicryEffectPayload::dimension,
			ByteBufCodecs.VAR_INT, MimicryEffectPayload::kindOrdinal,
			Vec3.STREAM_CODEC, MimicryEffectPayload::position,
			Vec3.STREAM_CODEC, MimicryEffectPayload::direction,
			MimicryEffectPayload::new);

	private final ResourceKey<Level> dimension;
	private final int kindOrdinal;
	private final Vec3 position;
	private final Vec3 direction;

	public MimicryEffectPayload(ResourceKey<Level> dimension, Kind kind, Vec3 position, Vec3 direction) {
		this(dimension, kind.wireId, position, direction);
	}

	private MimicryEffectPayload(ResourceKey<Level> dimension, int kindOrdinal, Vec3 position, Vec3 direction) {
		this.dimension = dimension;
		this.kindOrdinal = kindOrdinal;
		this.position = position;
		this.direction = direction;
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

	public Vec3 direction() {
		return direction;
	}

	@Override
	public Type<MimicryEffectPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.level() instanceof ClientLevel level && level.dimension() == dimension) {
			for (var kind : Kind.values()) {
				if (kindOrdinal == kind.wireId) {
					MimicryCombatEffects.trigger(level, kind, position, direction);
					return;
				}
			}
		}
	}

	public enum Kind {
		HIT(0), HEAVY_HIT(1), CHARGE_READY(2), GUARD_BLOCK(3), PUSH(5);

		private final int wireId;

		Kind(int wireId) {
			this.wireId = wireId;
		}
	}
}
