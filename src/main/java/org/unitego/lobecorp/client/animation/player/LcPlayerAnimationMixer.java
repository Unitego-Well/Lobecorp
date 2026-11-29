package org.unitego.lobecorp.client.animation.player;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcAnimationTransitionSettings;
import org.unitego.lobecorp.animation.LcRotationTransitionMode;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy.Channel;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

public class LcPlayerAnimationMixer {
	private static final Comparator<Identifier> LAYER_ORDER = Comparator.comparingInt(PlayerAnimationLayers::weight)
			.thenComparing(Comparator.naturalOrder());
	private final Map<Identifier, LayerState> history = new HashMap<>();

	public LcPlayerModelPose mix(LcPlayerModelPose base, LcPlayerModelPose reference, List<Input> inputs, double tick) {
		return mix(base, reference, inputs, tick, Set.of());
	}

	protected LcPlayerModelPose mix(LcPlayerModelPose base, LcPlayerModelPose reference, List<Input> inputs,
	                                double tick, Set<String> changedItemBones) {
		var groups = new TreeMap<Identifier, List<Input>>(LAYER_ORDER);
		for (var input : inputs) {
			groups.computeIfAbsent(input.policy().layer(), _ -> new ArrayList<>()).add(input);
		}
		for (var layer : history.keySet()) {
			groups.putIfAbsent(layer, List.of());
		}

		var pose = base;
		for (var entry : groups.entrySet()) {
			var layer = entry.getKey();
			var result = mixLayer(pose, reference, entry.getValue(), history.get(layer), tick, changedItemBones);
			if (result == null) {
				history.remove(layer);
			} else {
				history.put(layer, result);
				pose = result.pose();
			}
		}
		return pose;
	}

	public boolean active() {
		return !history.isEmpty();
	}

	public boolean firstPersonActive() {
		return history.values().stream().anyMatch(LayerState::firstPerson);
	}

	public void discard(Identifier layer, UUID id) {
		var state = history.get(layer);
		if (state != null && state.playbacks().stream().anyMatch(playback -> playback.id().equals(id))) {
			history.remove(layer);
		}
	}

	public double progress(Identifier layer) {
		var state = history.get(layer);
		return state == null ? 1 : state.progress();
	}

	private static @Nullable LayerState mixLayer(LcPlayerModelPose base, LcPlayerModelPose reference, List<Input> inputs,
	                                             @Nullable LayerState previous, double tick, Set<String> changedItemBones) {
		var live = inputs.stream().filter(input -> !input.stopped() && input.policy().weight() > 0).toList();
		var playbacks = live.stream().map(Input::playback).toList();
		boolean same = previous != null && samePlaybacks(previous.playbacks(), playbacks);
		var transition = same ? previous.transition() : begin(reference, inputs, playbacks, previous, tick);
		if (transition == null) {
			return null;
		}
		if (previous != null && !changedItemBones.isEmpty()) {
			transition = transition.withoutBones(changedItemBones);
		}

		double progress = transition.progress(tick);
		if (same) {
			progress = Math.max(progress, previous.progress());
		}
		if (live.isEmpty() && progress >= 1) {
			return null;
		}

		var targets = new ArrayList<LcPlayerPoseContribution>(live.size());
		for (int index = 0; index < live.size(); index++) {
			var input = live.get(index);
			var last = same && previous.progress() > 0 ? previous.displayed().targetAt(index) : null;
			targets.add(input.contribution(input.policy(), last));
		}
		var target = LcPlayerPoseContribution.stack(targets);
		var contribution = LcPlayerPoseContribution.blend(transition.origin(), target, progress,
				transition.mode(), transition.rotation(), same ? previous.displayed() : null);
		var result = contribution.evaluate(base, reference);
		boolean firstPerson = playbacks.stream().anyMatch(Playback::firstPerson)
				|| progress < 1 && transition.firstPersonOrigin();
		return new LayerState(playbacks, transition, progress, result.displayed(), base, result.pose(), firstPerson);
	}

	private static @Nullable LayerTransition begin(LcPlayerModelPose reference, List<Input> inputs, List<Playback> next,
	                                               @Nullable LayerState previous, double tick) {
		if (previous == null) {
			var tail = lateTail(inputs, tick);
			if (next.isEmpty()) {
				return tail;
			}
			if (tail != null) {
				var settings = next.getLast().settings();
				int entering = next.stream().mapToInt(playback -> playback.settings().fadeInTicks()).max().orElse(0);
				return new LayerTransition(tail.origin(), tail.startedTick(), Math.max(tail.ticks(), entering),
						settings.animationTransitionMode(), settings.rotationTransitionMode(), tail.firstPersonOrigin());
			}
		}

		var before = previous == null ? List.<Playback>of() : previous.playbacks();
		var entries = next.stream().filter(playback -> !containsActive(before, playback)).toList();
		var exits = before.stream().filter(playback -> !containsActive(next, playback)).toList();
		var origin = previous == null ? LcPlayerPoseContribution.identity()
				: previous.displayed().freezeDisplayed(previous.base(), previous.pose(), reference);
		boolean arms = previous != null && previous.firstPerson();
		int entering = entries.stream().mapToInt(playback -> playback.settings().fadeInTicks()).max().orElse(0);
		int leaving = exits.stream().mapToInt(playback -> playback.settings().fadeOutTicks()).max().orElse(0);
		if (entries.isEmpty() && !exits.isEmpty()) {
			var settings = exits.getLast().settings();
			return new LayerTransition(origin, tick, leaving, settings.fadeOutTransitionMode(),
					settings.fadeOutRotationTransitionMode(), arms);
		}

		var settings = (entries.isEmpty() ? next : entries).getLast().settings();
		boolean replacing = origin != LcPlayerPoseContribution.identity();
		int duration = entries.isEmpty() ? settings.fadeInTicks() : Math.max(entering, leaving);
		return new LayerTransition(origin, tick, duration,
				replacing ? settings.animationTransitionMode() : settings.fadeInTransitionMode(),
				replacing ? settings.rotationTransitionMode() : settings.fadeInRotationTransitionMode(), arms);
	}

	private static @Nullable LayerTransition lateTail(List<Input> inputs, double tick) {
		var tails = inputs.stream().filter(input -> input.stopped() && input.fadeOutProgress() < 1 && input.policy().weight() > 0).toList();
		if (tails.isEmpty()) {
			return null;
		}

		var last = tails.getLast();
		var settings = last.policy().transitions();
		var sources = tails.stream().map(input -> input.contribution(input.policy().withWeight(
				input.policy().weight() * input.fadeInProgress()), null)).toList();
		return new LayerTransition(LcPlayerPoseContribution.stack(sources),
				tick - last.fadeOutProgress() * settings.fadeOutTicks(), settings.fadeOutTicks(),
				settings.fadeOutTransitionMode(), settings.fadeOutRotationTransitionMode(),
				tails.stream().anyMatch(input -> input.playback().firstPerson()));
	}

	private static boolean samePlaybacks(List<Playback> previous, List<Playback> current) {
		if (previous.size() != current.size()) {
			return false;
		}

		for (int index = 0; index < previous.size(); index++) {
			if (!previous.get(index).sameActive(current.get(index))) {
				return false;
			}
		}
		return true;
	}

	private static boolean containsActive(List<Playback> playbacks, Playback target) {
		for (var playback : playbacks) {
			if (playback.sameActive(target)) {
				return true;
			}
		}
		return false;
	}

	public record Input(UUID id, long revision, boolean stopped, double fadeInProgress, double fadeOutProgress,
	                    LcPlayerModelPose pose, LcPlayerAnimationPolicy policy, Map<String, Set<Channel>> channels,
	                    Map<String, Double> boneWeights) {
		private Playback playback() {
			return new Playback(id, revision, policy.transitions(), channels, policy.firstPersonArms() && policy.weight() > 0);
		}

		private LcPlayerPoseContribution contribution(LcPlayerAnimationPolicy target, @Nullable LcPlayerPoseContribution previous) {
			return LcPlayerPoseContribution.of(pose, target, previous, channels, boneWeights);
		}
	}

	private record Playback(UUID id, long revision, LcAnimationTransitionSettings settings,
	                        Map<String, Set<Channel>> channels, boolean firstPerson) {
		private boolean sameActive(Playback other) {
			return id.equals(other.id)
					&& revision == other.revision
					&& firstPerson == other.firstPerson
					&& channels.equals(other.channels)
					&& settings.fadeInTicks() == other.settings.fadeInTicks()
					&& settings.fadeInTransitionMode() == other.settings.fadeInTransitionMode()
					&& settings.fadeInRotationTransitionMode() == other.settings.fadeInRotationTransitionMode()
					&& settings.animationTransitionMode() == other.settings.animationTransitionMode()
					&& settings.rotationTransitionMode() == other.settings.rotationTransitionMode()
					&& settings.blendType() == other.settings.blendType();
		}
	}

	private record LayerTransition(LcPlayerPoseContribution origin, double startedTick, int ticks,
	                               LcTransitionMode mode,
	                               LcRotationTransitionMode rotation, boolean firstPersonOrigin) {
		private LayerTransition withoutBones(Set<String> bones) {
			return new LayerTransition(origin.withoutBones(bones), startedTick, ticks, mode, rotation, firstPersonOrigin);
		}

		private double progress(double tick) {
			return ticks == 0 ? 1 : Math.clamp((tick - startedTick) / ticks, 0, 1);
		}
	}

	private record LayerState(List<Playback> playbacks, LayerTransition transition, double progress,
	                          LcPlayerPoseContribution displayed, LcPlayerModelPose base, LcPlayerModelPose pose,
	                          boolean firstPerson) {
	}
}
