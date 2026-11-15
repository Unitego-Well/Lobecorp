package org.unitego.lobecorp.animation.hitbox;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.attachment.LcAnimationAnchor;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.hitbox.HitboxAnimationTarget;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;

import java.util.*;

/// 显式绑定已有命中框；位置单位为格，激活窗口单位为动画秒，右边界不包含。
public class AnimationHitboxRuntime {
	private static final Map<ServerLevel, List<AnimationHitboxBinding>> LEVELS = new IdentityHashMap<>();

	public static AnimationHitboxBinding bind(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                          @Nullable String locator, LcTransform offset,
	                                          double startSeconds, double endSeconds) {
		if (animation.level() != hitbox.level() || hitbox.isRemoved() || animation.isStopped()
				|| !Double.isFinite(startSeconds) || startSeconds < 0
				|| Double.isNaN(endSeconds) || endSeconds <= startSeconds) {
			return AnimationHitboxBinding.inactive(animation, hitbox);
		}

		var anchor = locator == null ? LcAnimationAnchor.bone(animation, bone, offset)
				: LcAnimationAnchor.locator(animation, bone, locator, offset);
		var target = new HitboxAnimationTarget(hitbox, Set.of(HitboxAnimationTarget.Channel.POSITION,
				HitboxAnimationTarget.Channel.ROTATION));
		LcAttachmentBinding spatial = null;
		try {
			anchor.resolve();
			spatial = animation.attach(target, anchor);
			if (spatial.isReleased()) {
				return AnimationHitboxBinding.inactive(animation, hitbox);
			}
			hitbox.setSwept(true);
			hitbox.resetSweepHistory();
			spatial.update();
			var binding = new AnimationHitboxBinding(animation, hitbox, spatial, startSeconds, endSeconds);
			binding.update();
			hitbox.setClientResolved(true);
			org.unitego.lobecorp.world.hitbox.HitboxManager.send(hitbox,
					new org.unitego.lobecorp.network.tc.HitboxBindingPayload(hitbox.id(), animation.id(),
							bone, locator, offset, hitbox.size(), hitbox.template().purpose(), startSeconds, endSeconds));
			LEVELS.computeIfAbsent(animation.level(), _ -> new ArrayList<>()).add(binding);
			return binding;
		} catch (RuntimeException | Error failure) {
			if (spatial != null) {
				spatial.release();
				hitbox.setSwept(false);
			}
			if (failure instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("动画命中框绑定失败，已取消本次绑定：播放={}，命中框={}，骨骼={}，定位点={}",
					animation.id(), hitbox.id(), bone, locator, failure);
			return AnimationHitboxBinding.inactive(animation, hitbox);
		}
	}

	/// 在空间附着更新之后、命中框结算之前推进。
	public static void tick(ServerLevel level) {
		var bindings = LEVELS.get(level);
		if (bindings == null) {
			return;
		}

		for (var binding : List.copyOf(bindings)) {
			try {
				binding.update();
			} catch (RuntimeException failure) {
				binding.close();
				Lobecorp.LOGGER.warn("动画命中框更新失败，已释放绑定", failure);
			}
		}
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
