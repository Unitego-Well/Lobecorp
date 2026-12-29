package org.unitego.lobecorp.api.hitbox;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxBinding;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxRuntime;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 动画驱动命中框的公开接入入口，窗口按播放实例累计秒数计算。
public class AnimationHitboxes {
	public static AnimationHitboxBinding bind(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                          @Nullable String locator, LcTransform offset,
	                                          double startSeconds, double endSeconds) {
		return AnimationHitboxRuntime.bind(animation, hitbox, bone, locator, offset, startSeconds, endSeconds);
	}

	/// 绑定动画命中框，并让长方体尺寸随骨骼世界缩放变化。
	public static AnimationHitboxBinding bindScaled(LcAnimationInstance animation, HitboxInstance hitbox, String bone,
	                                                @Nullable String locator, LcTransform offset,
	                                                double startSeconds, double endSeconds) {
		return AnimationHitboxRuntime.bind(animation, hitbox, bone, locator, offset, startSeconds, endSeconds, true);
	}

	public static void tick(ServerLevel level) {
		AnimationHitboxRuntime.tick(level);
	}

	public static void clear(ServerLevel level) {
		AnimationHitboxRuntime.clear(level);
	}

	public static void prune(MinecraftServer server) {
		AnimationHitboxRuntime.prune(server);
	}

	public static void clear(MinecraftServer server) {
		AnimationHitboxRuntime.clear(server);
	}
}
