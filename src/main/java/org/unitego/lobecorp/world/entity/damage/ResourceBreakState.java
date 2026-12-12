package org.unitego.lobecorp.world.entity.damage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.unitego.lobecorp.Lobecorp;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.LcRegistrieKeys;

import java.util.Optional;
import java.util.Objects;

public record ResourceBreakState(Optional<Holder<PanicType>> panicType, Optional<Holder<SoulType>> soulType,
                                 boolean panicBroken, boolean soulBroken, double soulHealthPenaltyRatio) {
	public static final ResourceBreakState EMPTY = new ResourceBreakState(Optional.empty(), Optional.empty(), false, false, 0);
	public static final Codec<ResourceBreakState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.<Holder<PanicType>>xmap(
					id -> DeferredHolder.create(LcRegistrieKeys.PANIC_TYPE, id),
					holder -> id(holder, LcRegistries.PANIC_TYPE))
					.optionalFieldOf("panic_type").forGetter(ResourceBreakState::panicType),
			Identifier.CODEC.<Holder<SoulType>>xmap(
					id -> DeferredHolder.create(LcRegistrieKeys.SOUL_TYPE, id),
					holder -> id(holder, LcRegistries.SOUL_TYPE))
					.optionalFieldOf("soul_type").forGetter(ResourceBreakState::soulType),
			Codec.BOOL.optionalFieldOf("panic_broken", false).forGetter(ResourceBreakState::panicBroken),
			Codec.BOOL.optionalFieldOf("soul_broken", false).forGetter(ResourceBreakState::soulBroken),
			Codec.DOUBLE.optionalFieldOf("soul_health_penalty_ratio", 0.0).forGetter(ResourceBreakState::soulHealthPenaltyRatio)
	).apply(instance, ResourceBreakState::new));
	public static final StreamCodec<ByteBuf, ResourceBreakState> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.optional(Identifier.STREAM_CODEC.<Holder<PanicType>>map(
					id -> DeferredHolder.create(LcRegistrieKeys.PANIC_TYPE, id),
					holder -> id(holder, LcRegistries.PANIC_TYPE))), ResourceBreakState::panicType,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC.<Holder<SoulType>>map(
					id -> DeferredHolder.create(LcRegistrieKeys.SOUL_TYPE, id),
					holder -> id(holder, LcRegistries.SOUL_TYPE))), ResourceBreakState::soulType,
			ByteBufCodecs.BOOL, ResourceBreakState::panicBroken,
			ByteBufCodecs.BOOL, ResourceBreakState::soulBroken,
			ByteBufCodecs.DOUBLE, ResourceBreakState::soulHealthPenaltyRatio,
			ResourceBreakState::new);

	public ResourceBreakState {
		if (!Double.isFinite(soulHealthPenaltyRatio) || soulHealthPenaltyRatio < 0 || soulHealthPenaltyRatio > 1) {
			Lobecorp.LOGGER.warn("Corrected invalid max health reduction ratio in resource depletion state: ratio={}, panicType={}, soulType={}",
					soulHealthPenaltyRatio, panicType, soulType);
		}
		soulHealthPenaltyRatio = Double.isFinite(soulHealthPenaltyRatio) ? Math.clamp(soulHealthPenaltyRatio, 0, 1) : 0;
	}

	public ResourceBreakState(Optional<Holder<PanicType>> panicType, Optional<Holder<SoulType>> soulType,
	                          boolean panicBroken, boolean soulBroken) {
		this(panicType, soulType, panicBroken, soulBroken, 0);
	}

	private static <T> Identifier id(Holder<T> holder, Registry<T> registry) {
		return holder.unwrapKey().map(ResourceKey::identifier)
				.orElseGet(() -> Objects.requireNonNull(registry.getKey(holder.value()), "资源耗尽类型尚未注册"));
	}

	public ResourceBreakState withSoulHealthPenaltyRatio(double ratio) {
		return new ResourceBreakState(panicType, soulType, panicBroken, soulBroken, ratio);
	}
}
