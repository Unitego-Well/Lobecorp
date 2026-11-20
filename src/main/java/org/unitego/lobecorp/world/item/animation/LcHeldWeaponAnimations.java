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
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.world.item.component.equipment.WeaponHeldAnimations;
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

		var main = configuration(player, InteractionHand.MAIN_HAND);
		var off = configuration(player, InteractionHand.OFF_HAND);
		var configuration = main == null ? off : main;
		if (configuration == null) {
			clear(player);
			return;
		}

		var session = SESSIONS.computeIfAbsent(player, _ -> new Session(player));
		boolean paired = main != null && main == off;
		var arm = main != null ? player.getMainArm() : player.getMainArm().getOpposite();
		session.update(player, configuration, paired, arm);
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

		return player.getItemInHand(hand).getItem() instanceof IEgoWeapon weapon
				? weapon.component(WeaponHeldAnimations.class).orElse(null) : null;
	}

	private static class Session {
		private Vec3 previousPosition;
		private long previousTick;
		private long updatedTick = Long.MIN_VALUE;
		private final LcMovementAnimationController movement = new LcMovementAnimationController();
		private final List<Retiring> retiring = new ArrayList<>();
		private @Nullable LcAnimationDefinitionRef selected;
		private Set<HumanoidArm> selectedArms = Set.of();
		private @Nullable LcAnimationInstance animation;

		private Session(Player player) {
			previousPosition = player.position();
			previousTick = player.level().getGameTime();
		}

		private void update(Player player, WeaponHeldAnimations configuration, boolean paired, HumanoidArm arm) {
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
			var next = configuration.select(paired, arm, movement.moving());
			var nextArms = configuration.usesPaired(paired)
					? Set.of(HumanoidArm.RIGHT, HumanoidArm.LEFT) : Set.of(arm);
			if (next != null && next.equals(selected) && animation != null
					&& nextArms.equals(selectedArms) && !animation.isStopped() && animation.level() == player.level()) {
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
			selectedArms = nextArms;
			animation = LcServerAnimations.play(player, next);
			if (animation != null) {
				animation.setVisualItemArms(nextArms);
			}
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
			selectedArms = Set.of();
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
