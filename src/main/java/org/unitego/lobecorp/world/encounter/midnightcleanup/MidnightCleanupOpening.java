package org.unitego.lobecorp.world.encounter.midnightcleanup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.network.tc.encounter.EncounterStatePayload;
import org.unitego.lobecorp.util.encounter.MidnightCleanupViewUtil;
import org.unitego.lobecorp.util.horde.HordePresenceUtil;
import org.unitego.lobecorp.world.horde.HordeInstance;
import org.unitego.lobecorp.world.horde.HordeSavedData;

import java.util.*;

import static org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter.SPEED_ID;
import static org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter.SUBTITLE_WIDTH_FACTOR;

/// 服务端开幕状态，仅拥有本次临时属性，不改变基础速度或已有修饰符。
public class MidnightCleanupOpening {
	private final Map<ServerPlayer, Lock> locks = new HashMap<>();
	/// 每位玩家在同一事件中只触发一次，离开范围或重连不重置。
	private final Map<UUID, Set<UUID>> played = new HashMap<>();
	private final Map<UUID, Map<UUID, Observation>> observations = new HashMap<>();
	private final Map<UUID, Set<UUID>> closed = new HashMap<>();

	/// 超出字幕走廊时返回无穷大，内部用同一投影区分完整演出与较宽的字幕范围。
	private static double corridorDistanceSquared(ServerPlayer player, HordeInstance event, double station) {
		var point = player.position();
		var center = event.route().point(station, 0);
		var direction = event.route().point(Math.min(event.route().length(), station + 1), 0)
				.subtract(event.route().point(Math.max(0, station - 1), 0)).normalize();
		if (!HordePresenceUtil.contains(point, station, center, direction, 0, event.route().length(),
				event.rules().width() * SUBTITLE_WIDTH_FACTOR / 2)) {
			return Double.POSITIVE_INFINITY;
		}

		double dx = point.x - center.x, dz = point.z - center.z;
		return dx * dx + dz * dz;
	}

	public static Identifier speedModifierId() {
		return SPEED_ID;
	}

	private static void release(ServerPlayer player) {
		var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(SPEED_ID);
		}
	}

	private static void sendBanner(ServerPlayer player, UUID event, boolean opening) {
		send(player, event, opening, true, player.getYRot(), player.getXRot());
	}

	private static void send(ServerPlayer player, UUID event, boolean opening, boolean bannerOnly, float yaw, float pitch) {
		var tag = new CompoundTag();
		tag.putString("id", event.toString());
		tag.putString("kind", "presentation");
		tag.putString("definition", MidnightCleanupEncounter.ID.toString());
		var body = new CompoundTag();
		body.putBoolean("opening", opening);
		body.putBoolean("banner_only", bannerOnly);
		body.putFloat("target_yaw", yaw);
		body.putFloat("target_pitch", pitch);
		tag.put("body", body);
		PacketDistributor.sendToPlayer(player, new EncounterStatePayload(tag));
	}

	public void start(MinecraftServer server, HordeInstance event) {
		if (!event.presentationEnabled() || !MidnightCleanupEncounter.ID.equals(event.profile())) {
			return;
		}

		var seen = played.computeIfAbsent(event.id(), _ -> new HashSet<>());
		var positions = observations.computeIfAbsent(event.id(), _ -> new HashMap<>());
		for (var player : server.getPlayerList().getPlayers()) {
			var id = player.getUUID();
			if (seen.contains(id)) {
				continue;
			}

			if (player.isSpectator() || !player.isAlive() || !player.level().dimension().equals(event.dimension())) {
				positions.remove(id);
				continue;
			}

			double station = event.route().nearest(player.position(), 0, event.route().length());
			double distance = corridorDistanceSquared(player, event, station);
			if (!Double.isFinite(distance)) {
				positions.remove(id);
				continue;
			}

			double arrival = HordePresenceUtil.arrival(station, event.tick(), event.movementSpeed());
			double halfWidth = event.rules().width() / 2;
			boolean originalCorridor = distance <= halfWidth * halfWidth;
			if (event.finished() || arrival > MidnightCleanupEncounter.OPENING_WARNING_TICKS) {
				positions.put(id, new Observation(event.tick(), arrival, originalCorridor));
				continue;
			}

			var previous = positions.remove(id);
			seen.add(id);
			boolean crossedWindow = previous != null && previous.tick() == event.tick() - 1
					&& previous.inside() && previous.arrival() > MidnightCleanupEncounter.OPENING_WARNING_TICKS;
			boolean initialWindow = previous == null && event.tick() <= 1
					&& arrival >= MidnightCleanupEncounter.OPENING_WARNING_TICKS - 1;
			if (arrival <= 0 || !originalCorridor || !crossedWindow && !initialWindow || locks.containsKey(player)) {
				sendBanner(player, event.id(), true);
				continue;
			}

			var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.removeModifier(SPEED_ID);
				speed.addTransientModifier(new AttributeModifier(SPEED_ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
			var center = event.route().point(HordePresenceUtil.center(event.head(), event.tail()), 0);
			var toward = center.subtract(player.getEyePosition());
			float targetYaw = (float) Math.toDegrees(Math.atan2(toward.z, toward.x)) - 90;
			float targetPitch = (float) -Math.toDegrees(Math.atan2(toward.y, toward.horizontalDistance()));
			locks.put(player, new Lock(event.id(), server.getTickCount() + MidnightCleanupViewUtil.CENTER_END));
			send(player, event.id(), true, false, targetYaw, targetPitch);
		}
	}

	public void tick(MinecraftServer server, HordeSavedData data) {
		locks.entrySet().removeIf(entry -> {
			var player = entry.getKey();
			var lock = entry.getValue();
			var event = data.events().get(lock.event());
			if (server.getTickCount() >= lock.until() || !player.isAlive() || player.isSpectator()
					|| server.getPlayerList().getPlayer(player.getUUID()) != player || event == null
					|| !player.level().dimension().equals(event.dimension())) {
				release(player);
				return true;
			}

			return false;
		});
		played.keySet().removeIf(id -> !data.events().containsKey(id));
		observations.keySet().removeIf(id -> !data.events().containsKey(id));
		closed.keySet().removeIf(id -> !data.events().containsKey(id));
		for (var event : data.events().values()) {
			start(server, event);
			closing(server, event, false);
		}
	}

	public void finish(MinecraftServer server, HordeInstance event) {
		if (!event.presentationEnabled() || !MidnightCleanupEncounter.ID.equals(event.profile())) {
			return;
		}
		closing(server, event, true);

		played.remove(event.id());
		observations.remove(event.id());
		locks.entrySet().removeIf(entry -> {
			if (entry.getValue().event().equals(event.id())) {
				release(entry.getKey());
				return true;
			}

			return false;
		});
	}

	private void closing(MinecraftServer server, HordeInstance event, boolean forced) {
		if (!event.presentationEnabled() || !MidnightCleanupEncounter.ID.equals(event.profile())) {
			return;
		}
		// 站程从零开始，起点尚未到收尾时刻时整条线路都无需逐玩家判断。
		if (!forced && event.closingRemaining(0) >= 0) {
			return;
		}

		var sent = closed.computeIfAbsent(event.id(), _ -> new HashSet<>());
		for (var player : server.getPlayerList().getPlayers()) {
			if (sent.contains(player.getUUID()) || !player.isAlive() || player.isSpectator()
					|| !player.level().dimension().equals(event.dimension())) {
				continue;
			}

			var lock = locks.get(player);
			boolean interrupted = forced && lock != null && lock.event().equals(event.id());
			double station = event.route().nearest(player.position(), 0, event.route().length());
			if (!forced && event.closingRemaining(station) >= 0
					|| !interrupted && !Double.isFinite(corridorDistanceSquared(player, event, station))) {
				continue;
			}

			if (sent.add(player.getUUID())) {
				skip(player, event.id());
				sendBanner(player, event.id(), false);
			}
		}
	}

	public void skip(ServerPlayer player, UUID eventId) {
		var lock = locks.get(player);
		if (lock == null || !lock.event().equals(eventId)) {
			return;
		}
		locks.remove(player);
		release(player);
	}

	public void clear() {
		locks.keySet().forEach(MidnightCleanupOpening::release);
		locks.clear();
		played.clear();
		observations.clear();
		closed.clear();
	}

	private record Observation(long tick, double arrival, boolean inside) {
	}

	private record Lock(UUID event, int until) {
	}
}
