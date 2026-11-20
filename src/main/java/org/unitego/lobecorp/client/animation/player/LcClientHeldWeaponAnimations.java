package org.unitego.lobecorp.client.animation.player;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcAnimationTransitionSettings;
import org.unitego.lobecorp.animation.LcMovementAnimationController;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.client.animation.LcClientAnimations.PlayerFrame;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.world.item.component.equipment.WeaponHeldAnimations;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class LcClientHeldWeaponAnimations {
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	private LcClientHeldWeaponAnimations() {
	}

	public static void tick() {
		var level = Minecraft.getInstance().level;
		if (level == null) {
			SESSIONS.clear();
			return;
		}

		var active = level.players().stream().map(Player::getUUID).collect(Collectors.toSet());
		SESSIONS.keySet().removeIf(id -> !active.contains(id));
		for (var player : level.players()) {
			var configuration = configuration(player);
			sessionFor(player).updateBinding(player, configuration);
		}
	}

	public static List<PlayerFrame> frames(int entityId, float partialTick) {
		var session = SESSIONS.values().stream().filter(value -> value.player.getId() == entityId).findFirst().orElse(null);
		return session == null ? List.of() : session.frames(partialTick);
	}

	protected static Session sessionFor(Player player) {
		return SESSIONS.compute(player.getUUID(), (_, existing) -> existing != null && existing.player == player
				? existing : new Session(player));
	}

	public static boolean hasFirstPersonAnimation(int entityId) {
		var session = SESSIONS.values().stream().filter(value -> value.player.getId() == entityId).findFirst().orElse(null);
		return session != null && session.hasFirstPersonAnimation();
	}

	public static boolean moving(Player player) {
		var session = SESSIONS.get(player.getUUID());
		return session != null && session.movement.moving();
	}

	public static double movementLegWeight(Player player, float partialTick) {
		var session = SESSIONS.get(player.getUUID());
		return session == null ? 1 : session.previousLegWeight + (session.legWeight - session.previousLegWeight) * partialTick;
	}

	private static @Nullable WeaponHeldAnimations configuration(Player player) {
		var main = player.getItemInHand(InteractionHand.MAIN_HAND);
		var off = player.getItemInHand(InteractionHand.OFF_HAND);
		if (main.getItem() instanceof IEgoWeapon weapon) {
			return weapon.component(WeaponHeldAnimations.class).orElse(null);
		}
		if (ItemHands.canUse(player, InteractionHand.OFF_HAND) && off.getItem() instanceof IEgoWeapon weapon) {
			return weapon.component(WeaponHeldAnimations.class).orElse(null);
		}
		return null;
	}

	protected static class Session {
		private final Player player;
		private final LcMovementAnimationController movement = new LcMovementAnimationController();
		private double previousLegWeight = 1;
		private double legWeight = 1;
		private double tick = Double.NaN;
		private double playbackSpeed = 1;
		private @Nullable LcAnimationDefinitionRef selected;
		private Set<HumanoidArm> selectedArms = Set.of();
		private boolean paired;
		private HumanoidArm arm = HumanoidArm.RIGHT;
		private double time;
		private double startedTick;
		private long revision;
		private final List<Retiring> retiring = new ArrayList<>();
		private final Map<LcAnimationDefinitionRef, Map<Set<HumanoidArm>, UUID>> identities = new IdentityHashMap<>();

		private Session(Player player) {
			this.player = player;
		}

		private void updateBinding(Player player, @Nullable WeaponHeldAnimations configuration) {
			double now = player.tickCount;
			if (tick == now) {
				return;
			}
			movement.updateSmoothed(player);
			previousLegWeight = legWeight;
			double step = 1.0 / LcMovementAnimationController.TRANSITION_TICKS;
			legWeight = Math.clamp(legWeight + (movement.moving() ? -step : step), 0, 1);
			paired = configuration != null && ItemHands.canUse(player, InteractionHand.OFF_HAND)
					&& player.getOffhandItem().getItem() instanceof IEgoWeapon offWeapon
					&& offWeapon.component(WeaponHeldAnimations.class).orElse(null) == configuration
					&& player.getMainHandItem().getItem() instanceof IEgoWeapon mainWeapon
					&& mainWeapon.component(WeaponHeldAnimations.class).orElse(null) == configuration
					&& configuration.usesPaired(true);
			arm = player.getMainHandItem().getItem() instanceof IEgoWeapon
					? player.getMainArm() : player.getMainArm().getOpposite();
			double elapsed = Double.isNaN(tick) ? 0 : Math.max(0, now - tick);
			tick = now;
			time += elapsed * playbackSpeed / 20.0;
			for (var entry : retiring) {
				entry.time += elapsed * entry.speed / 20.0;
			}
			retiring.removeIf(entry -> now - entry.retireTick >= LcMovementAnimationController.TRANSITION_TICKS);

			var next = configuration == null ? null : configuration.select(paired, arm, movement.moving());
			var nextArms = configuration != null && configuration.usesPaired(paired)
					? Set.of(HumanoidArm.RIGHT, HumanoidArm.LEFT) : Set.of(arm);
			double nextSpeed = movement.moving() && configuration != null
					? movement.playbackSpeed(configuration.referenceSpeed()) : 1;
			if (Objects.equals(next, selected) && nextArms.equals(selectedArms)) {
				playbackSpeed = nextSpeed;
				return;
			}

			if (selected != null) {
				retiring.add(new Retiring(selected, time, playbackSpeed, now, startedTick, selectedArms, revision));
			}
			selected = next;
			selectedArms = nextArms;
			time = 0;
			revision++;
			playbackSpeed = nextSpeed;
			for (var entry : List.copyOf(retiring)) {
				if (entry.definition == next && entry.arms.equals(nextArms)) {
					time = entry.time;
					startedTick = now;
					retiring.remove(entry);
					return;
				}
			}
			startedTick = now;
		}

		private List<PlayerFrame> frames(float partialTick) {
			if (selected == null && retiring.isEmpty()) {
				return List.of();
			}

			var result = new ArrayList<PlayerFrame>();
			double fraction = Math.clamp(partialTick, 0, 1);
			double now = tick + fraction;
			var current = selected == null ? null : frame(selected, time + fraction * playbackSpeed / 20,
					selectedArms, startedTick, playbackSpeed, revision, -1, now);
			if (current != null) {
				result.add(current);
			}
			for (var entry : retiring) {
				var retired = frame(entry.definition, entry.time + fraction * entry.speed / 20,
						entry.arms, entry.startTick, entry.speed, entry.revision, entry.retireTick, now);
				if (retired != null) {
					result.add(retired);
				}
			}
			return List.copyOf(result);
		}

		private static double transitionProgress(double elapsed) {
			return Math.clamp(elapsed / LcMovementAnimationController.TRANSITION_TICKS, 0, 1);
		}

		private boolean hasFirstPersonAnimation() {
			return selected != null || !retiring.isEmpty();
		}

		private @Nullable PlayerFrame frame(LcAnimationDefinitionRef definition, double animationTime,
		                                    Set<HumanoidArm> arms, double startTick, double animationSpeed,
		                                    long playbackRevision, double retireTick, double now) {
			var content = LcGeckoResources.localContent(definition);
			if (content == null) {
				return null;
			}
			var policy = definition.resolve().playerPolicy();
			if (policy == null) {
				return null;
			}
			var identity = identities.computeIfAbsent(definition, _ -> new HashMap<>())
					.computeIfAbsent(arms, _ -> UUID.randomUUID());
			boolean stopped = retireTick >= 0;
			var transition = policy.transitions();
			var settings = new LcAnimationTransitionSettings(LcMovementAnimationController.TRANSITION_TICKS,
					LcMovementAnimationController.TRANSITION_TICKS, LcTransitionMode.OVERLAP, LcTransitionMode.OVERLAP,
					transition.fadeInRotationTransitionMode(), transition.fadeOutRotationTransitionMode(),
					LcTransitionMode.OVERLAP, transition.rotationTransitionMode(), transition.blendType());
			var snapshot = new LcAnimationSnapshot(identity,
					player.getId(), definition.id(), content, definition.resolve().animationName(), animationTime,
					animationSpeed, false, stopped, LcSkeletalPose.empty(), Map.of(), LcTransform.identity(), null, Set.of(),
					policy.withLayer(PlayerAnimationLayers.REGULAR).withTransitions(settings),
					(long) tick, playbackRevision, (long) startTick, (long) retireTick,
					stopped ? LcAnimationTermination.STOPPED : LcAnimationTermination.NONE,
					LcSkeletalPose.empty(), stopped, (long) retireTick, arms);
			double fadeIn = transitionProgress((stopped ? retireTick : now) - startTick);
			double fadeOut = stopped ? transitionProgress(now - retireTick) : 0;
			return new PlayerFrame(snapshot, animationTime, fadeIn, fadeOut);
		}
	}

	private static class Retiring {
		private final LcAnimationDefinitionRef definition;
		private double time;
		private final double speed;
		private final double retireTick;
		private final double startTick;
		private final long revision;
		private final Set<HumanoidArm> arms;

		private Retiring(LcAnimationDefinitionRef definition, double time, double speed, double retireTick, double startTick,
		                 Set<HumanoidArm> arms, long revision) {
			this.definition = definition;
			this.time = time;
			this.speed = speed;
			this.retireTick = retireTick;
			this.startTick = startTick;
			this.arms = arms;
			this.revision = revision;
		}
	}
}
