package org.unitego.lobecorp.animation.definition;

import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class LcAnimationTimeline {
	private final List<TimedAction> actions;
	private final List<Consumer<LcAnimationContext>> tickActions;
	private final List<Consumer<LcAnimationInstance>> stopActions;

	protected LcAnimationTimeline(Builder builder) {
		actions = builder.actions.stream().sorted(Comparator.comparingDouble(TimedAction::seconds)).toList();
		tickActions = List.copyOf(builder.tickActions);
		stopActions = List.copyOf(builder.stopActions);
	}

	public static Builder builder() {
		return new Builder();
	}

	public List<TimedAction> actions() {
		return actions;
	}

	public List<Consumer<LcAnimationContext>> tickActions() {
		return tickActions;
	}

	public List<Consumer<LcAnimationInstance>> stopActions() {
		return stopActions;
	}

	public static class Builder {
		private final List<TimedAction> actions = new ArrayList<>();
		private final List<Consumer<LcAnimationContext>> tickActions = new ArrayList<>();
		private final List<Consumer<LcAnimationInstance>> stopActions = new ArrayList<>();

		public Builder at(double seconds, Consumer<LcAnimationInstance> action) {
			actions.add(new TimedAction(seconds, action));
			return this;
		}

		public Builder onTick(Consumer<LcAnimationContext> action) {
			tickActions.add(Objects.requireNonNull(action));
			return this;
		}

		public Builder onStop(Consumer<LcAnimationInstance> action) {
			stopActions.add(Objects.requireNonNull(action));
			return this;
		}

		public LcAnimationTimeline build() {
			return new LcAnimationTimeline(this);
		}
	}

	public static class TimedAction {
		private static final String INVALID_ACTION_TIME = "Animation action time must be finite and non-negative";
		private final double seconds;
		private final Consumer<LcAnimationInstance> action;

		public TimedAction(double seconds, Consumer<LcAnimationInstance> action) {
			if (!Double.isFinite(seconds) || seconds < 0) {
				throw new IllegalArgumentException(INVALID_ACTION_TIME);
			}

			this.seconds = seconds;
			this.action = Objects.requireNonNull(action);
		}

		public double seconds() {
			return seconds;
		}

		public Consumer<LcAnimationInstance> action() {
			return action;
		}
	}
}
