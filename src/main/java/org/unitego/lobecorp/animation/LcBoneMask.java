package org.unitego.lobecorp.animation;

import com.geckolib.renderer.base.GeoRenderState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import org.jspecify.annotations.Nullable;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public class LcBoneMask {
	private final Set<String> bones;
	private final Predicate<GeoRenderState> condition;
	private final int suppressTicks;
	private final int restoreTicks;
	private final @Nullable ToDoubleFunction<GeoRenderState> weightSource;

	public LcBoneMask(Set<String> bones, Predicate<GeoRenderState> condition, int suppressTicks, int restoreTicks) {
		this(bones, condition, suppressTicks, restoreTicks, null);
	}

	private LcBoneMask(Set<String> bones, Predicate<GeoRenderState> condition, int suppressTicks, int restoreTicks,
	                   @Nullable ToDoubleFunction<GeoRenderState> weightSource) {
		if (suppressTicks < 0 || restoreTicks < 0) {
			throw new IllegalArgumentException("遮罩过渡时长不能为负数");
		}
		this.bones = Set.copyOf(bones);
		this.condition = Objects.requireNonNull(condition);
		this.suppressTicks = suppressTicks;
		this.restoreTicks = restoreTicks;
		this.weightSource = weightSource;
	}

	public static LcBoneMask weighted(Set<String> bones, ToDoubleFunction<GeoRenderState> weight) {
		return new LcBoneMask(bones, _ -> false, 0, 0, Objects.requireNonNull(weight));
	}

	public LcBoneMask mirrored(UnaryOperator<String> mirror) {
		return new LcBoneMask(bones.stream().map(mirror).collect(Collectors.toSet()), condition, suppressTicks, restoreTicks, weightSource);
	}

	public static class Playback {
		private Object identity;
		private double previousAge = Double.NEGATIVE_INFINITY;
		private Map<String, Double> weights = Map.of();
		private final Map<LcBoneMask, Fade> fades = new HashMap<>();

		public Map<String, Double> sample(Object playback, List<LcBoneMask> rules, GeoRenderState state, double age) {
			if (!Objects.equals(identity, playback) || age < previousAge) {
				identity = playback;
				previousAge = Double.NEGATIVE_INFINITY;
				fades.clear();
			} else if (age == previousAge) {
				return weights;
			}
			previousAge = age;
			var result = new HashMap<String, Double>();
			for (var rule : rules) {
				if (rule.weightSource != null) {
					double weight = Math.clamp(rule.weightSource.applyAsDouble(state), 0, 1);
					rule.bones.forEach(bone -> result.merge(bone, weight, Math::min));
					continue;
				}
				var fade = fades.computeIfAbsent(rule, _ -> new Fade());
				boolean suppressed = rule.condition.test(state);
				double target = suppressed ? 0 : 1;
				if (fade.target != target) {
					fade.from = fade.at(age);
					fade.target = target;
					fade.start = age;
					fade.duration = suppressed ? rule.suppressTicks : rule.restoreTicks;
				}
				double weight = fade.at(age);
				for (var bone : rule.bones) {
					result.merge(bone, weight, Math::min);
				}
			}
			weights = Map.copyOf(result);
			return weights;
		}
	}

	private static class Fade {
		private double from = 1;
		private double target = 1;
		private double start;
		private int duration;

		private double at(double age) {
			return duration == 0 ? target : from + (target - from) * Math.clamp((age - start) / duration, 0, 1);
		}
	}
}
