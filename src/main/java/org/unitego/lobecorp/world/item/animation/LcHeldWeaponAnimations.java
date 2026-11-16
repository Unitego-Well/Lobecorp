package org.unitego.lobecorp.world.item.animation;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.world.item.component.equipment.WeaponHeldAnimations;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.IdentityHashMap;
import java.util.Map;

public class LcHeldWeaponAnimations {
	/// 水平速度单位为格/tick；起停阈值分离，避免低速抖动反复切换片段。
	private static final double START_SPEED = 0.01;
	private static final double STOP_SPEED = 0.005;
	private static final double SPEED_SMOOTHING = 0.4;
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
		private double speed;
		private boolean moving;
		private @Nullable LcAnimationDefinitionRef selected;
		private @Nullable LcAnimationInstance animation;

		private Session(Player player) {
			previousPosition = player.position();
			previousTick = player.level().getGameTime();
		}

		private void update(Player player, WeaponHeldAnimations configuration, boolean paired, HumanoidArm arm) {
			long tick = player.level().getGameTime();
			long elapsed = tick - previousTick;
			var delta = player.position().subtract(previousPosition);
			previousPosition = player.position();
			previousTick = tick;
			boolean reset = elapsed <= 0 || delta.lengthSqr() > TELEPORT_DISTANCE * TELEPORT_DISTANCE;
			double actualSpeed = reset || player.isPassenger() ? 0 : delta.horizontalDistance() / elapsed;
			speed = reset ? 0 : speed + (actualSpeed - speed) * SPEED_SMOOTHING;
			moving = speed > (moving ? STOP_SPEED : START_SPEED);
			var next = configuration.select(paired, arm, moving);
			if (selected != next || animation == null || animation.isStopped() || animation.level() != player.level()) {
				stop();
				selected = next;
				animation = LcServerAnimations.play(player, next);
			}

			if (animation != null && !animation.isStopped()) {
				animation.setSpeed(moving ? speed / configuration.referenceSpeed() : 1);
			}
		}

		private void stop() {
			if (animation != null) {
				animation.stop();
				animation = null;
			}
		}
	}
}
