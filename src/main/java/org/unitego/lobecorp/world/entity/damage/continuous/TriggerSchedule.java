package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record TriggerSchedule(int intervalTicks, CooldownMode mode, List<TriggerRule> rules,
                              int sharedRemaining, Map<Identifier, Integer> independentRemaining) {
	public static final Codec<TriggerSchedule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.intRange(1, Integer.MAX_VALUE).fieldOf("interval").forGetter(TriggerSchedule::intervalTicks),
			CooldownMode.CODEC.fieldOf("mode").forGetter(TriggerSchedule::mode),
			TriggerRule.CODEC.listOf().fieldOf("rules").forGetter(TriggerSchedule::rules),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("shared_remaining").forGetter(TriggerSchedule::sharedRemaining),
			Codec.unboundedMap(Identifier.CODEC, Codec.intRange(0, Integer.MAX_VALUE))
					.fieldOf("independent_remaining").forGetter(TriggerSchedule::independentRemaining)
	).apply(instance, TriggerSchedule::new));

	public TriggerSchedule {
		intervalTicks = Math.max(1, intervalTicks);
		sharedRemaining = Math.max(0, sharedRemaining);

		rules = List.copyOf(rules);
		independentRemaining = Map.copyOf(independentRemaining);
	}

	public TriggerSchedule fresh(boolean periodic) {
		return new TriggerSchedule(intervalTicks, mode, rules, periodic ? intervalTicks : 0, Map.of());
	}

	public TriggerSchedule elapse(int ticks) {
		if (ticks <= 0 || sharedRemaining == 0 && independentRemaining.isEmpty()) {
			return this;
		}

		var next = new LinkedHashMap<Identifier, Integer>();
		independentRemaining.forEach((key, value) -> {
			if (value > ticks) {
				next.put(key, value - ticks);
			}
		});
		return new TriggerSchedule(intervalTicks, mode, rules, Math.max(0, sharedRemaining - ticks), next);
	}

	public boolean ready(Identifier action) {
		return mode == CooldownMode.SHARED ? sharedRemaining == 0 : independentRemaining.getOrDefault(action, 0) == 0;
	}

	public TriggerSchedule triggered(Identifier action, boolean periodic) {
		if (periodic || mode == CooldownMode.SHARED) {
			return new TriggerSchedule(intervalTicks, mode, rules, intervalTicks, independentRemaining);
		}

		var next = new LinkedHashMap<>(independentRemaining);
		next.put(action, intervalTicks);
		return new TriggerSchedule(intervalTicks, mode, rules, sharedRemaining, next);
	}

	public enum CooldownMode {
		SHARED, INDEPENDENT;

		public static final Codec<CooldownMode> CODEC = Codec.STRING.xmap(CooldownMode::valueOf, CooldownMode::name);
	}
}
