package org.unitego.lobecorp.world.entity.damage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.Optional;

public record ResourceBreakState(Optional<Identifier> panicType, Optional<Identifier> soulType,
                                 boolean panicBroken, boolean soulBroken, double soulHealthPenaltyRatio) {
	public static final ResourceBreakState EMPTY = new ResourceBreakState(Optional.empty(), Optional.empty(), false, false, 0);
	public static final Codec<ResourceBreakState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.optionalFieldOf("panic_type").forGetter(ResourceBreakState::panicType),
			Identifier.CODEC.optionalFieldOf("soul_type").forGetter(ResourceBreakState::soulType),
			Codec.BOOL.optionalFieldOf("panic_broken", false).forGetter(ResourceBreakState::panicBroken),
			Codec.BOOL.optionalFieldOf("soul_broken", false).forGetter(ResourceBreakState::soulBroken),
			Codec.DOUBLE.optionalFieldOf("soul_health_penalty_ratio", 0.0).forGetter(ResourceBreakState::soulHealthPenaltyRatio)
	).apply(instance, ResourceBreakState::new));
	public static final StreamCodec<ByteBuf, ResourceBreakState> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.optional(Identifier.STREAM_CODEC), ResourceBreakState::panicType,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC), ResourceBreakState::soulType,
			ByteBufCodecs.BOOL, ResourceBreakState::panicBroken,
			ByteBufCodecs.BOOL, ResourceBreakState::soulBroken,
			ByteBufCodecs.DOUBLE, ResourceBreakState::soulHealthPenaltyRatio,
			ResourceBreakState::new);

	public ResourceBreakState {
		if (!Double.isFinite(soulHealthPenaltyRatio) || soulHealthPenaltyRatio < 0 || soulHealthPenaltyRatio > 1) {
			Lobecorp.LOGGER.warn("资源耗尽状态中的生命上限扣减比例无效，已修正：比例={}，恐慌类型={}，灵魂类型={}",
					soulHealthPenaltyRatio, panicType, soulType);
		}
		soulHealthPenaltyRatio = Double.isFinite(soulHealthPenaltyRatio) ? Math.clamp(soulHealthPenaltyRatio, 0, 1) : 0;
	}

	public ResourceBreakState(Optional<Identifier> panicType, Optional<Identifier> soulType,
	                          boolean panicBroken, boolean soulBroken) {
		this(panicType, soulType, panicBroken, soulBroken, 0);
	}

	public ResourceBreakState withSoulHealthPenaltyRatio(double ratio) {
		return new ResourceBreakState(panicType, soulType, panicBroken, soulBroken, ratio);
	}
}
