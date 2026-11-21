package org.unitego.lobecorp.world.item.equipment.weapon;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;

import java.util.Optional;

/// 只在开始、重置或清除时替换附件；客户端使用世界 tick 和开始时间推算进度。
public record WeaponUseState(Optional<Charge> mainHand, Optional<Charge> offHand) {
	public static final WeaponUseState EMPTY = new WeaponUseState(Optional.empty(), Optional.empty());
	public static final StreamCodec<ByteBuf, WeaponUseState> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.optional(Charge.STREAM_CODEC), WeaponUseState::mainHand,
			ByteBufCodecs.optional(Charge.STREAM_CODEC), WeaponUseState::offHand,
			WeaponUseState::new);

	public Optional<Charge> get(InteractionHand hand) {
		return switch (hand) {
			case MAIN_HAND -> mainHand;
			case OFF_HAND -> offHand;
		};
	}

	public WeaponUseState with(InteractionHand hand, Optional<Charge> charge) {
		return switch (hand) {
			case MAIN_HAND -> new WeaponUseState(charge, offHand);
			case OFF_HAND -> new WeaponUseState(mainHand, charge);
		};
	}

	/// `startedAt` 和 `duration` 使用世界 tick；非正时长在开始时立即就绪。
	public record Charge(Identifier weapon, long startedAt, int duration, Mode mode) {
		public static final StreamCodec<ByteBuf, Charge> STREAM_CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Charge::weapon,
				ByteBufCodecs.VAR_LONG, Charge::startedAt,
				ByteBufCodecs.VAR_INT, Charge::duration,
				Mode.STREAM_CODEC, Charge::mode,
				Charge::new);

		public boolean ready(long now) {
			return now >= startedAt && (duration <= 0 || now - startedAt >= duration);
		}

		public float progress(long now) {
			if (now < startedAt) {
				return 0.0F;
			}

			if (duration <= 0) {
				return 1.0F;
			}

			return Math.clamp((float) (now - startedAt) / duration, 0.0F, 1.0F);
		}
	}

	public enum Mode {
		PENDING,
		AIMING,
		COOLDOWN;

		public static final StreamCodec<ByteBuf, Mode> STREAM_CODEC = ByteBufCodecs.idMapper(
				index -> switch (index) {
					case 0 -> PENDING;
					case 1 -> AIMING;
					case 2 -> COOLDOWN;
					default -> throw new IllegalArgumentException("未知武器使用模式：" + index);
				},
				mode -> switch (mode) {
					case PENDING -> 0;
					case AIMING -> 1;
					case COOLDOWN -> 2;
				});
	}
}
