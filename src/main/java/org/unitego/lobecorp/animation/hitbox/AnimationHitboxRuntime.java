package org.unitego.lobecorp.animation.hitbox;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.unitego.lobecorp.animation.attachment.LcAnimationAnchor;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.hitbox.HitboxAnimationTarget;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// 显式绑定已有命中框；位置单位为格，激活窗口单位为动画秒，右边界不包含。
public class AnimationHitboxRuntime {
	private static final Map<ServerLevel, List<AnimationHitboxBinding>> LEVELS = new IdentityHashMap<>();

	public static AnimationHitboxBinding bind(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                          @Nullable String locator, LcTransform offset,
	                                          double startSeconds, double endSeconds) {
		if (animation.level() != hitbox.level() || hitbox.isRemoved() || animation.isStopped()
				|| !Double.isFinite(startSeconds) || startSeconds < 0
				|| Double.isNaN(endSeconds) || endSeconds <= startSeconds) {
			throw new IllegalArgumentException("Invalid animation hitbox binding or time window");
		}

		var anchor = locator == null ? LcAnimationAnchor.bone(animation, bone, offset)
				: LcAnimationAnchor.locator(animation, bone, locator, offset);
		var target = new HitboxAnimationTarget(hitbox, Set.of(HitboxAnimationTarget.Channel.POSITION,
				HitboxAnimationTarget.Channel.ROTATION));
		anchor.resolve();
		var spatial = animation.attach(target, anchor);
		try {
			hitbox.setSwept(true);
			hitbox.resetSweepHistory();
			spatial.update();
			var binding = new AnimationHitboxBinding(animation, hitbox, spatial, startSeconds, endSeconds);
			binding.update();
			LEVELS.computeIfAbsent(animation.level(), _ -> new ArrayList<>()).add(binding);
			return binding;
		} catch (RuntimeException | Error failure) {
			spatial.release();
			hitbox.setSwept(false);
			throw failure;
		}
	}

	/// 在空间附着更新之后、命中框结算之前推进。
	public static void tick(ServerLevel level) {
		var bindings = LEVELS.get(level);
		if (bindings == null) {
			return;
		}

		List.copyOf(bindings).forEach(AnimationHitboxBinding::update);
		bindings.removeIf(AnimationHitboxBinding::isClosed);
		if (bindings.isEmpty()) {
			LEVELS.remove(level);
		}
	}

	public static void clear(ServerLevel level) {
		var bindings = LEVELS.remove(level);
		if (bindings != null) {
			List.copyOf(bindings).forEach(AnimationHitboxBinding::close);
		}
	}

	public static void prune(MinecraftServer server) {
		var active = new ArrayList<ServerLevel>();
		server.getAllLevels().forEach(active::add);
		LEVELS.keySet().stream().filter(level -> level.getServer() == server && !active.contains(level))
				.toList().forEach(AnimationHitboxRuntime::clear);
	}

	public static void clear(MinecraftServer server) {
		LEVELS.keySet().stream().filter(level -> level.getServer() == server).toList().forEach(AnimationHitboxRuntime::clear);
	}
}
