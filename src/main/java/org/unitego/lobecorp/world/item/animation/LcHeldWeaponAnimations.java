package org.unitego.lobecorp.world.item.animation;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcAnimationTransitionSettings;
import org.unitego.lobecorp.animation.LcMovementAnimationController;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.world.item.component.weapon.WeaponHeldAnimations;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LcHeldWeaponAnimations {
	private static final double TELEPORT_DISTANCE = 16;
	private static final Map<Player, Session> SESSIONS = new IdentityHashMap<>();

	public static void tick(Player player) {
		if (!(player.level() instanceof ServerLevel) || !player.isAlive() || player.isSpectator()) {
			clear(player);
			return;
		}

		var binding = binding(player);
		if (binding == null) {
			clear(player);
			return;
		}

		var session = SESSIONS.computeIfAbsent(player, _ -> new Session(player));
		session.update(player, binding);
	}

	public static @Nullable Binding binding(Player player) {
		var main = configuration(player, InteractionHand.MAIN_HAND);
		var off = configuration(player, InteractionHand.OFF_HAND);
		var configuration = main != null ? main : off;
		if (configuration == null) {
			return null;
		}

		var hand = main != null ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		var arm = LcHeldItemTrack.arm(player, hand);
		var primary = LcHeldItemTrack.capture(arm, player.getItemInHand(hand));
		boolean paired = configuration.usesPaired(main != null && main == off);
		var tracks = paired ? Set.of(primary, LcHeldItemTrack.capture(arm.getOpposite(), player.getOffhandItem()))
				: Set.of(primary);
		return new Binding(configuration, paired, arm, tracks);
	}

	public static void clear(Player player) {
		var session = SESSIONS.remove(player);
		if (session != null) {
			session.stop();
		}
	}

	public static void clear(MinecraftServer server) {
		for (var player : SESSIONS.keySet().stream().filter(player -> player.level().getServer() == server).toList()) {
			clear(player);
		}
	}

	private static @Nullable WeaponHeldAnimations configuration(Player player, InteractionHand hand) {
		if (!ItemHands.canUse(player, hand)) {
			return null;
		}

		return IEgoWeapon.provider(player.getItemInHand(hand).getItem()) instanceof IEgoWeapon weapon
				? weapon.component(WeaponHeldAnimations.class).orElse(null) : null;
	}

	public record Binding(WeaponHeldAnimations configuration, boolean paired, HumanoidArm arm, Set<LcHeldItemTrack> tracks) {
		public Binding {
			tracks = Set.copyOf(tracks);
		}
	}

	private static class Session {
		private Vec3 previousPosition;
		private long previousTick;
		private long updatedTick = Long.MIN_VALUE;
		private final LcMovementAnimationController movement = new LcMovementAnimationController();
		private final List<Retiring> retiring = new ArrayList<>();
		private @Nullable LcAnimationDefinitionRef selected;
		private Set<LcHeldItemTrack> selectedTracks = Set.of();
		private @Nullable LcAnimationInstance animation;

		private Session(Player player) {
			previousPosition = player.position();
			previousTick = player.level().getGameTime();
		}

		private void update(Player player, Binding binding) {
			long tick = player.level().getGameTime();
			if (tick == updatedTick) {
				return;
			}

			updatedTick = tick;
			long elapsed = tick - previousTick;
			var delta = player.position().subtract(previousPosition);
			previousPosition = player.position();
			previousTick = tick;
			boolean reset = elapsed <= 0 || delta.lengthSqr() > TELEPORT_DISTANCE * TELEPORT_DISTANCE;
			double actualSpeed = reset || player.isPassenger() ? 0 : delta.horizontalDistance() / elapsed;
			if (reset) {
				movement.reset();
			} else {
				movement.updateSmoothed(actualSpeed, tick);
			}

			retireExpired(tick);
			var configuration = binding.configuration();
			var next = configuration.select(binding.paired(), binding.arm(), movement.moving());
			if (next != null && next.equals(selected) && animation != null
					&& binding.tracks().equals(selectedTracks) && !animation.isStopped() && animation.level() == player.level()) {
				updateSpeed(configuration);
				return;
			}

			if (next == null) {
				stopCurrent();
				stopRetiring();
				return;
			}

			if (animation != null && !animation.isStopped()) {
				animation.retireVisual();
				retiring.add(new Retiring(animation, tick + LcMovementAnimationController.TRANSITION_TICKS));
			}
			selected = next;
			selectedTracks = binding.tracks();
			animation = LcServerAnimations.playHeld(player, next, selectedTracks);
			if (animation != null && animation.playerPolicy() != null) {
				var policy = animation.playerPolicy();
				var transitions = policy.transitions();
				animation.setPlayerPolicy(policy.withTransitions(new LcAnimationTransitionSettings(
						LcMovementAnimationController.TRANSITION_TICKS, LcMovementAnimationController.TRANSITION_TICKS,
						LcTransitionMode.OVERLAP, LcTransitionMode.OVERLAP, transitions.fadeInRotationTransitionMode(),
						transitions.fadeOutRotationTransitionMode(), LcTransitionMode.OVERLAP,
						transitions.rotationTransitionMode(), transitions.blendType())));
			}
			updateSpeed(configuration);
		}

		private void updateSpeed(WeaponHeldAnimations configuration) {
			if (animation == null || animation.isStopped()) {
				return;
			}

			animation.setSpeed(movement.moving() ? movement.playbackSpeed(configuration.referenceSpeed()) : 1);
		}

		private void retireExpired(long tick) {
			var iterator = retiring.iterator();
			while (iterator.hasNext()) {
				var entry = iterator.next();
				if (tick < entry.untilTick() && !entry.animation().isFullyStopped()) {
					continue;
				}

				entry.animation().stop();
				iterator.remove();
			}
		}

		private void stopCurrent() {
			if (animation != null) {
				animation.retireVisual();
				animation.stop();
				animation = null;
			}
			selected = null;
			selectedTracks = Set.of();
		}

		private void stop() {
			stopCurrent();
			stopRetiring();
		}

		private void stopRetiring() {
			retiring.forEach(entry -> entry.animation().stop());
			retiring.clear();
		}
	}

	private record Retiring(LcAnimationInstance animation, long untilTick) {
	}
}
