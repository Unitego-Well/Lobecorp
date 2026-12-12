package org.unitego.lobecorp.world.hitbox;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.HitboxDebugSubscriptionPayload;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.network.tc.HitboxCreatePayload;
import org.unitego.lobecorp.network.tc.HitboxRemovePayload;
import org.unitego.lobecorp.network.tc.HitboxUpdatePayload;
import org.unitego.lobecorp.network.tc.animation.LcAnimationSync;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// 每位订阅观察者在当前维度已收到的碰撞盒调试状态。
public class HitboxDebugSync {
	private static final double FIXED_RANGE = 64.0;
	private static final Map<ServerPlayer, HitboxDebugSync> SUBSCRIBERS = new WeakHashMap<>();
	private final ResourceKey<Level> dimension;
	private final Map<Integer, PublishedHitbox> published = new LinkedHashMap<>();

	public HitboxDebugSync(ResourceKey<Level> dimension) {
		this.dimension = dimension;
	}

	public static void subscribe(ServerPlayer player, HitboxDebugSubscriptionPayload request) {
		if (!player.level().dimension().equals(request.dimension())) {
			return;
		}

		if (!request.enabled()) {
			clear(player);
			return;
		}

		var current = SUBSCRIBERS.get(player);
		if (current != null && current.dimension.equals(request.dimension())) {
			return;
		}

		PacketDistributor.sendToPlayer(player, request);
		SUBSCRIBERS.put(player, new HitboxDebugSync(request.dimension()));
	}

	public static void clear(ServerPlayer player) {
		SUBSCRIBERS.remove(player);
	}

	protected static void tick(ServerLevel level) {
		if (SUBSCRIBERS.isEmpty()) {
			return;
		}

		for (var player : level.players()) {
			var subscriber = SUBSCRIBERS.get(player);
			if (subscriber != null && subscriber.dimension.equals(level.dimension())) {
				subscriber.sync(level, hitbox -> visibleTo(player, hitbox),
						packet -> PacketDistributor.sendToPlayer(player, packet));
			}
		}
	}

	public void sync(ServerLevel level, Predicate<HitboxInstance> visible, Consumer<CustomPacketPayload> send) {
		if (!dimension.equals(level.dimension())) {
			return;
		}

		var data = level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA);
		for (var iterator = published.keySet().iterator(); iterator.hasNext(); ) {
			int id = iterator.next();
			var hitbox = data.get(id);
			if (hitbox == null || !visible.test(hitbox)) {
				send.accept(new HitboxRemovePayload(dimension, id));
				iterator.remove();
			}
		}

		for (var hitbox : data.instances()) {
			if (!hitbox.isPublished() || !visible.test(hitbox)) {
				continue;
			}

			int id = hitbox.id();
			var binding = hitbox.clientBinding();
			boolean active = hitbox.publishedActive();
			var previous = published.get(id);
			if (previous == null) {
				send.accept(new HitboxCreatePayload(dimension, HitboxSnapshot.published(hitbox)));
			} else if (binding == null || previous.active() != active) {
				send.accept(new HitboxUpdatePayload(dimension, HitboxSnapshot.published(hitbox)));
			}

			if (binding != null && (previous == null || previous.binding() != binding)) {
				send.accept(binding);
			}

			if (previous == null || previous.binding() != binding || previous.active() != active) {
				published.put(id, new PublishedHitbox(binding, active));
			}
		}
	}

	private static boolean visibleTo(ServerPlayer player, HitboxInstance hitbox) {
		var source = hitbox.source();
		if (source != null) {
			return source.level() == hitbox.level() && !source.isRemoved()
					&& LcAnimationSync.isTrackingOrSelf(player, source);
		}

		return player.distanceToSqr(hitbox.position()) < FIXED_RANGE * FIXED_RANGE;
	}

	private record PublishedHitbox(@Nullable HitboxBindingPayload binding, boolean active) {
	}
}
