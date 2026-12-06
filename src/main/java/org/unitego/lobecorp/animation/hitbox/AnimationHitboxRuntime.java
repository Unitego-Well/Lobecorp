package org.unitego.lobecorp.animation.hitbox;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.attachment.LcAnimationAnchor;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.network.tc.HitboxUpdatePayload;
import org.unitego.lobecorp.network.tc.HitboxRemovePayload;
import org.unitego.lobecorp.world.hitbox.HitboxSnapshot;
import org.unitego.lobecorp.world.hitbox.HitboxAnimationTarget;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.*;

/// 显式绑定已有命中框；位置单位为格，激活窗口单位为动画秒，右边界不包含。
public class AnimationHitboxRuntime {
	private static final Map<ServerLevel, List<AnimationHitboxBinding>> LEVELS = new IdentityHashMap<>();

	public static AnimationHitboxBinding bind(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                          @Nullable String locator, LcTransform offset,
	                                          double startSeconds, double endSeconds) {
		return bind(animation, hitbox, bone, locator, offset, startSeconds, endSeconds, false);
	}

	public static AnimationHitboxBinding bind(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                          @Nullable String locator, LcTransform offset,
	                                          double startSeconds, double endSeconds, boolean scaleWithBone) {
		if (animation.level() != hitbox.level() || hitbox.isRemoved() || animation.isStopped()
				|| !Double.isFinite(startSeconds) || startSeconds < 0
				|| Double.isNaN(endSeconds) || endSeconds <= startSeconds) {
			return AnimationHitboxBinding.inactive(animation, hitbox);
		}

		var baseSize = hitbox.size();
		boolean scaled = scaleWithBone && baseSize instanceof BoxSize;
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
			var binding = new AnimationHitboxBinding(animation, hitbox, spatial, startSeconds, endSeconds, scaled);
			binding.update();
			var payload = new HitboxBindingPayload(hitbox.level().dimension(), hitbox.id(), animation.id(),
					bone, locator, offset, baseSize, hitbox.template().purpose(), startSeconds, endSeconds, scaled);
			hitbox.setClientBinding(payload);
			if (hitbox.isPublished()) {
				HitboxManager.send(hitbox, payload);
			}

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
			Lobecorp.LOGGER.warn("Animation hitbox binding failed and was canceled: playback={}, hitbox={}, bone={}, locator={}",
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

		Map<LcAnimationInstance, Map<Double, LcSkeletalPose>> sampledPoses = new IdentityHashMap<>();
		for (var binding : List.copyOf(bindings)) {
			try {
				binding.update(sampledPoses);
			} catch (RuntimeException failure) {
				binding.close();
				Lobecorp.LOGGER.warn("Animation hitbox update failed; binding released", failure);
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

	public static void syncTracking(Entity entity, boolean tracking, Consumer<CustomPacketPayload> send) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		for (var binding : LEVELS.getOrDefault(level, List.of())) {
			var hitbox = binding.hitbox();
			var payload = hitbox.clientBinding();
			if (binding.isClosed() || !hitbox.isPublished() || hitbox.isRemoved() || hitbox.source() != entity || payload == null) {
				continue;
			}
			if (tracking) {
				send.accept(payload);
				send.accept(new HitboxUpdatePayload(hitbox.level().dimension(), HitboxSnapshot.of(hitbox, hitbox.publishedActive())));
			} else {
				send.accept(new HitboxRemovePayload(hitbox.level().dimension(), hitbox.id()));
			}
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
