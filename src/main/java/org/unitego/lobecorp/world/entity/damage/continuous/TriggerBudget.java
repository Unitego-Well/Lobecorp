package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/// -1表示不限次；字符批次按实际结算字符数扣除次数。
public record TriggerBudget(int remaining, Consumption consumption) {
	public static final Codec<TriggerBudget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("remaining").forGetter(TriggerBudget::remaining),
			Consumption.CODEC.fieldOf("consumption").forGetter(TriggerBudget::consumption)
	).apply(instance, TriggerBudget::new));

	public TriggerBudget {
		if (remaining < -1) {
			remaining = 0;
		}
		consumption = consumption == null ? Consumption.ATTEMPT : consumption;
	}

	public enum Consumption {
		ATTEMPT, ACTUAL_DAMAGE;

		public static final Codec<Consumption> CODEC = Codec.STRING.xmap(Consumption::valueOf, Consumption::name);
	}
}
