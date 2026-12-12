package org.unitego.lobecorp.network.tc.animation;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.attachment.LcAttachmentSnapshot;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcAnchorReference;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.network.tc.attachment.LcAttachmentStatePayload;
import org.unitego.lobecorp.world.hitbox.HitboxAnimationTarget;
import org.unitego.lobecorp.world.item.animation.LcAttachedItemSnapshot;
import org.unitego.lobecorp.world.item.animation.LcAttachedItems;

import java.nio.charset.StandardCharsets;
import java.util.*;

/// 追踪关系只决定收件人；同步不会回放技能或动画时间线事件。
@SuppressWarnings("resource")
public class LcAnimationSync {
	private static final Map<Entity, Set<UUID>> TRACKERS = new WeakHashMap<>();
	// 死亡重生会替换 ServerPlayer，同一连接仍须保留已发送实例以删除旧帧。
	private static final Map<ServerGamePacketListenerImpl, PlayerState> PLAYERS = new WeakHashMap<>();
	/// 只缓存不可变内容编码；连接发送基线仍由各玩家持有。
	private static final int CONTENT_CACHE_BYTES = 8 * 1024 * 1024, CONTENT_CACHE_ENTRIES = 64;
	private static final Map<String, EncodedContent> ENCODED_CONTENT = new LinkedHashMap<>(16, 0.75F, true);
	private static int encodedBytes;
	private static final int CONTENT_RETRY_TICKS = 40;

	public static void resendContent(ServerPlayer player, UUID instanceId, String version) {
		var state = state(player);
		var snapshot = requestedSnapshot(player, state, instanceId, version);
		long now = player.level().getServer().getTickCount();
		if (snapshot == null || !claimContentRetry(state.contentRetries, version, now)) {
			return;
		}
		sendContent(player, snapshot.content());
	}

	public static void resendAttachment(ServerPlayer player, UUID instanceId, String version, UUID attachmentId) {
		var state = state(player);
		var level = player.level();
		var binding = LcAttachments.get(level, attachmentId);
		if (requestedSnapshot(player, state, instanceId, version) == null || !state.attachments.containsKey(attachmentId)
				|| binding == null || binding.target() instanceof HitboxAnimationTarget) {
			return;
		}

		var snapshot = binding.snapshot();
		long now = level.getServer().getTickCount();
		if (snapshot.anchor().kind() != LcAnchorReference.Kind.ANIMATION || !instanceId.equals(snapshot.anchor().sourceId())
				|| !visibleTo(level, player, snapshot, state.snapshots.keySet())) {
			return;
		}

		state.attachmentRetries.values().removeIf(deadline -> deadline <= now);
		if (state.attachmentRetries.putIfAbsent(attachmentId, now + CONTENT_RETRY_TICKS) != null) {
			return;
		}

		var item = state.items.get(attachmentId);
		PacketDistributor.sendToPlayer(player, new LcAttachmentStatePayload(false, level.getGameTime(),
				List.of(snapshot), Set.of(), item == null ? List.of() : List.of(item)));
	}

	private static @Nullable LcAnimationSnapshot requestedSnapshot(ServerPlayer player, PlayerState state, UUID instanceId, String version) {
		var snapshot = state.snapshots.get(instanceId);
		return snapshot != null && snapshot.content().version().equals(version) && visibleTo(player.level(), player, snapshot)
				? snapshot : null;
	}

	static boolean claimContentRetry(Map<String, Long> deadlines, String version, long now) {
		deadlines.values().removeIf(deadline -> deadline <= now);
		return deadlines.putIfAbsent(version, now + CONTENT_RETRY_TICKS) == null;
	}

	public static void track(ServerPlayer player, Entity entity) {
		TRACKERS.computeIfAbsent(entity, _ -> new HashSet<>()).add(player.getUUID());
		var state = state(player);
		for (var snapshot : LcServerAnimations.snapshots(entity)) {
			send(player, state, snapshot, true);
		}

		syncAttachments(player);
	}

	public static void untrack(ServerPlayer player, Entity entity) {
		var trackers = TRACKERS.get(entity);
		if (trackers != null) {
			trackers.remove(player.getUUID());
		}

		var state = state(player);
		for (var snapshot : List.copyOf(state.snapshots.values())) {
			if (snapshot.ownerEntityId() == entity.getId()) {
				state.snapshots.remove(snapshot.instanceId());
				PacketDistributor.sendToPlayer(player, new LcAnimationRemovePayload(snapshot.instanceId(),
						LcAnimationTermination.UNTRACKED));
			}
		}

		syncAttachments(player);
	}

	public static boolean isTrackingOrSelf(ServerPlayer player, Entity entity) {
		return entity == player || TRACKERS.getOrDefault(entity, Set.of()).contains(player.getUUID());
	}

	public static void sync(ServerLevel level) {
		var snapshots = LcServerAnimations.snapshots(level);
		var attachments = visualAttachments(level);
		var items = itemDescriptions(level);
		for (var player : level.players()) {
			var state = state(player);
			var visible = syncAnimations(level, player, state, snapshots);
			syncAttachments(level, player, state, visible, attachments, items);
		}
	}

	private static Set<UUID> syncAnimations(ServerLevel level, ServerPlayer player, PlayerState state,
	                                       List<LcAnimationSnapshot> snapshots) {
		if (snapshots.isEmpty() && state.snapshots.isEmpty()) {
			return Collections.emptySet();
		}

		var visible = new HashSet<UUID>();
		for (var snapshot : snapshots) {
			if (visibleTo(level, player, snapshot)) {
				visible.add(snapshot.instanceId());
				send(player, state, snapshot, false);
			}
		}

		for (var id : List.copyOf(state.snapshots.keySet())) {
			if (!visible.contains(id)) {
				var previous = state.snapshots.get(id);
				PacketDistributor.sendToPlayer(player, new LcAnimationRemovePayload(id,
						previous.stopped() ? previous.termination() : LcAnimationTermination.UNAVAILABLE));
				state.snapshots.remove(id);
			}
		}
		return visible;
	}

	public static void sync(Entity entity) {
		if (entity.level() instanceof ServerLevel level) {
			sync(level);
		}
	}

	public static void remove(Entity entity, UUID instanceId) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		for (var player : level.players()) {
			var state = state(player);
			if (state.snapshots.remove(instanceId) != null) {
				PacketDistributor.sendToPlayer(player, new LcAnimationRemovePayload(instanceId,
						LcAnimationTermination.UNAVAILABLE));
			}
		}
	}

	public static void clear(Entity entity) {
		for (var snapshot : LcServerAnimations.snapshots(entity)) {
			remove(entity, snapshot.instanceId());
		}

		TRACKERS.remove(entity);
	}

	public static void clear(ServerLevel level) {
		TRACKERS.keySet().removeIf(entity -> entity.level() == level);
		for (var player : level.players()) {
			var state = PLAYERS.remove(player.connection);
			if (state == null) {
				continue;
			}

			for (var id : state.snapshots.keySet()) {
				PacketDistributor.sendToPlayer(player, new LcAnimationRemovePayload(id,
						LcAnimationTermination.WORLD_CLEAR));
			}

			PacketDistributor.sendToPlayer(player, new LcAttachmentStatePayload(true, level.getGameTime(),
					List.of(), Set.of(), List.of()));
		}
	}

	public static void clear(MinecraftServer server) {
		TRACKERS.keySet().removeIf(entity -> entity.level() instanceof ServerLevel level && level.getServer() == server);
		PLAYERS.keySet().removeIf(connection -> connection.player.level().getServer() == server);
		ENCODED_CONTENT.clear();
		encodedBytes = 0;
	}

	private static boolean visibleTo(ServerLevel level, ServerPlayer player, LcAnimationSnapshot snapshot) {
		if (snapshot.ownerEntityId() < 0 || snapshot.ownerEntityId() == player.getId()) {
			return true;
		}

		var owner = level.getEntity(snapshot.ownerEntityId());
		return owner != null && isTrackingOrSelf(player, owner);
	}

	private static void syncAttachments(ServerPlayer player) {
		var level = player.level();
		var state = state(player);
		syncAttachments(level, player, state, state.snapshots.keySet(),
				visualAttachments(level), itemDescriptions(level));
	}

	private static Map<UUID, LcAttachedItemSnapshot> itemDescriptions(ServerLevel level) {
		var items = LcAttachedItems.snapshots(level);
		if (items.isEmpty()) {
			return Map.of();
		}

		var descriptions = new HashMap<UUID, LcAttachedItemSnapshot>();
		items.forEach(item -> descriptions.put(item.bindingId(), item));
		return descriptions;
	}

	private static List<LcAttachmentSnapshot> visualAttachments(ServerLevel level) {
		var bindings = LcAttachments.bindings(level);
		return bindings.isEmpty() ? List.of() : bindings.stream()
				.filter(binding -> !(binding.target() instanceof HitboxAnimationTarget))
				.map(LcAttachmentBinding::snapshot).toList();
	}

	private static void syncAttachments(ServerLevel level, ServerPlayer player, PlayerState state,
	                                    Set<UUID> animations, List<LcAttachmentSnapshot> attachments,
	                                    Map<UUID, LcAttachedItemSnapshot> descriptions) {
		boolean full = !state.attachmentsInitialized;
		if (!full && attachments.isEmpty() && state.attachments.isEmpty() && state.items.isEmpty()) {
			return;
		}

		Map<UUID, LcAttachmentSnapshot> visible = new LinkedHashMap<>();
		var updates = new ArrayList<LcAttachmentSnapshot>();
		var updatedItems = new ArrayList<LcAttachedItemSnapshot>();
		for (var snapshot : attachments) {
			if (visibleTo(level, player, snapshot, animations)) {
				visible.put(snapshot.id(), snapshot);
				var item = descriptions.get(snapshot.id());
				var previousItem = state.items.get(snapshot.id());
				boolean itemChanged = item == null ? previousItem != null : !item.sameDisplay(previousItem);
				if (full || !snapshot.sameVisualState(state.attachments.get(snapshot.id())) || itemChanged) {
					updates.add(snapshot);
					if (item != null) {
						updatedItems.add(item);
					}
				}
			}
		}

		var removed = new HashSet<>(state.attachments.keySet());
		removed.removeAll(visible.keySet());
		if (full || !updates.isEmpty() || !removed.isEmpty()) {
			PacketDistributor.sendToPlayer(player, new LcAttachmentStatePayload(full,
					level.getGameTime(), updates, removed, updatedItems));
		}

		state.attachments.clear();
		state.attachments.putAll(visible);
		state.items.clear();
		if (!descriptions.isEmpty()) {
			for (var id : visible.keySet()) {
				var item = descriptions.get(id);
				if (item != null) {
					state.items.put(id, item);
				}
			}
		}
		state.attachmentsInitialized = true;
	}

	private static boolean visibleTo(ServerLevel level, ServerPlayer player, LcAttachmentSnapshot snapshot,
	                                 Set<UUID> animations) {
		var anchor = snapshot.anchor();
		var visible = switch (anchor.kind()) {
			case WORLD -> true;
			case ENTITY -> visibleEntity(level, player, anchor.entityId(), anchor.sourceId());
			case ANIMATION -> animations.contains(anchor.sourceId());
		};
		if (!visible) {
			return false;
		}

		var render = snapshot.renderAnchor();
		return render == null || render.entityId() == 0
				|| visibleEntity(level, player, render.entityId(), render.sourceId());
	}

	private static boolean visibleEntity(ServerLevel level, ServerPlayer player, int entityId, @Nullable UUID sourceId) {
		var entity = level.getEntity(entityId);
		if (entity == null || !entity.getUUID().equals(sourceId)) {
			return false;
		}

		return isTrackingOrSelf(player, entity);
	}

	private static PlayerState state(ServerPlayer player) {
		var state = PLAYERS.computeIfAbsent(player.connection, _ -> new PlayerState());
		if (!player.level().dimension().equals(state.dimension)) {
			state.snapshots.clear();
			state.attachments.clear();
			state.items.clear();
			state.attachmentsInitialized = false;
			state.contentRetries.clear();
			state.attachmentRetries.clear();
			state.dimension = player.level().dimension();
		}

		return state;
	}

	private static void send(ServerPlayer player, PlayerState state, LcAnimationSnapshot snapshot, boolean full) {
		var previous = state.snapshots.get(snapshot.instanceId());
		var payload = full || previous == null ? LcAnimationStatePayload.of(snapshot)
				: LcAnimationStatePayload.delta(snapshot, previous);
		if (payload == null) {
			return;
		}

		PacketDistributor.sendToPlayer(player, payload);
		state.snapshots.put(snapshot.instanceId(), snapshot);
	}

	private static void sendContent(ServerPlayer player, LcAnimationContent content) {
		var encoded = encodeContent(content);
		for (int index = 0; index < encoded.parts().size(); index++) {
			PacketDistributor.sendToPlayer(player, new LcAnimationContentPayload(content.modelId(), content.animationId(),
					content.version(), index, encoded.parts().size(), encoded.parts().get(index)));
		}
	}

	private static EncodedContent encodeContent(LcAnimationContent content) {
		var cached = ENCODED_CONTENT.get(content.version());
		if (cached != null) {
			return cached;
		}

		var json = new JsonObject();
		json.add("model", content.copyModelDefinition());
		json.add("animation", content.copyAnimationDefinition());
		var bytes = json.toString().getBytes(StandardCharsets.UTF_8);
		var count = Math.ceilDiv(bytes.length, LcAnimationContentPayload.CHUNK_BYTES);
		var parts = new ArrayList<byte[]>(count);
		for (int index = 0; index < count; index++) {
			var start = index * LcAnimationContentPayload.CHUNK_BYTES;
			var part = Arrays.copyOfRange(bytes, start, Math.min(bytes.length, start + LcAnimationContentPayload.CHUNK_BYTES));
			parts.add(part);
		}
		var encoded = new EncodedContent(List.copyOf(parts), bytes.length);
		if (bytes.length <= CONTENT_CACHE_BYTES) {
			while (!ENCODED_CONTENT.isEmpty() && (encodedBytes + bytes.length > CONTENT_CACHE_BYTES
					|| ENCODED_CONTENT.size() >= CONTENT_CACHE_ENTRIES)) {
				var oldest = ENCODED_CONTENT.entrySet().iterator();
				encodedBytes -= oldest.next().getValue().bytes();
				oldest.remove();
			}
			ENCODED_CONTENT.put(content.version(), encoded);
			encodedBytes += bytes.length;
		}
		return encoded;
	}

	private record EncodedContent(List<byte[]> parts, int bytes) {
	}

	private static class PlayerState {
		private final Map<UUID, LcAnimationSnapshot> snapshots = new HashMap<>();
		private final Map<UUID, LcAttachmentSnapshot> attachments = new HashMap<>();
		private final Map<UUID, LcAttachedItemSnapshot> items = new HashMap<>();
		private @Nullable ResourceKey<Level> dimension;
		private boolean attachmentsInitialized;
		private final Map<String, Long> contentRetries = new HashMap<>();
		private final Map<UUID, Long> attachmentRetries = new HashMap<>();
	}
}
