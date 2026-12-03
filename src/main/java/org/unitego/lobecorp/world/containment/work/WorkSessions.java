package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.containment.ContainmentSync;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomSnapshot;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomStatus;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot.Phase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class WorkSessions {
	private static final double QUEUE_RANGE_SQUARED = 36;
	private static final int HUD_SYNC_INTERVAL = 5;
	private static final Map<MinecraftServer, Map<UUID, WorkSession>> SERVERS = new HashMap<>();

	public static boolean queue(ServerPlayer player, UUID unitId, WorkType workType) {
		var level = player.level();
		var server = level.getServer();
		var data = FacilitySavedData.get(server);
		var facilityId = data.unitFacility(unitId).orElse(null);
		var facility = facilityId == null ? null : data.facility(facilityId).orElse(null);
		if (facility == null || !facility.supervisor().equals(player.getUUID()) || !facility.shiftActive()
				|| !player.isAlive() || player.isSpectator()) {
			return false;
		}

		var core = FacilityStations.loadedCore(level, data, unitId);
		if (core == null || !Objects.equals(core.facilityId(), facilityId) || core.specimenId() == null) {
			return false;
		}

		var specimen = data.specimen(facilityId, core.specimenId()).orElse(null);
		var position = GlobalPos.of(level.dimension(), core.getBlockPos());
		if (specimen == null || specimen.state() != SpecimenState.CONTAINED
				|| specimen.unitId().filter(unitId::equals).isEmpty() || specimen.unit().filter(position::equals).isEmpty()) {
			return false;
		}

		var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
		if (definition == null) {
			return false;
		}

		var room = core.refreshRoom(level);
		if (!sealed(room.status()) || !nearEntry(player, room.boundaryDoors())
				|| room.interiorPositions().contains(player.blockPosition())) {
			return false;
		}

		var sessions = SERVERS.computeIfAbsent(server, ignored -> new HashMap<>());
		if (sessions.containsKey(player.getUUID()) || sessions.values().stream().anyMatch(session -> session.unit.equals(unitId))) {
			return false;
		}

		var session = new WorkSession(player, unitId, facilityId, core.specimenId(), position, workType, specimen, definition, room);
		sessions.put(player.getUUID(), session);
		send(player, session, Phase.QUEUED, null);
		return true;
	}

	public static boolean interact(ServerPlayer player, UUID sessionId, int opportunity) {
		var session = sessions(player.level().getServer()).get(player.getUUID());
		if (session == null || !session.id.equals(sessionId) || !session.active() || !player.isAlive()
				|| player.isSpectator()) {
			return false;
		}

		var level = player.level();
		var core = coreAt(level, session.core, session.unit);
		var data = FacilitySavedData.get(level.getServer());
		var target = target(level, session);
		if (data.facility(session.facility).filter(FacilitySavedData.Facility::shiftActive).isEmpty()
				|| !validSpecimen(data, session, core, target)) {
			return false;
		}

		var room = core.refreshRoom(level);
		if (!validRoom(room, player, target)) {
			return false;
		}

		session.acceptRoom(room);
		if (!session.interact(player, opportunity, target)) {
			return false;
		}

		send(player, session, Phase.ACTIVE, target);
		return true;
	}

	public static boolean canPass(ServerPlayer player, UUID unitId) {
		var session = sessions(player.level().getServer()).get(player.getUUID());
		return session != null && session.unit.equals(unitId) && session.core.dimension().equals(player.level().dimension())
				&& player.isAlive() && !player.isSpectator();
	}

	public static void cancelFacility(MinecraftServer server, UUID facilityId) {
		for (var session : List.copyOf(sessions(server).values())) {
			if (session.facility.equals(facilityId)) {
				finish(server, session, Phase.SHIFT_ENDED);
			}
		}
	}

	public static void cancelUnit(MinecraftServer server, UUID unitId) {
		for (var session : List.copyOf(sessions(server).values())) {
			if (session.unit.equals(unitId)) {
				finish(server, session, Phase.CANCELLED);
			}
		}
	}

	public static void tick(MinecraftServer server) {
		for (var session : List.copyOf(sessions(server).values())) {
			update(server, session);
		}
	}

	public static void clear(MinecraftServer server) {
		SERVERS.remove(server);
	}

	public static void leaveLevel(ServerLevel level, ServerPlayer player) {
		var server = level.getServer();
		var session = sessions(server).get(player.getUUID());
		if (session != null && session.core.dimension().equals(level.dimension())) {
			finish(server, session, player.isDeadOrDying() ? Phase.DIED : Phase.CANCELLED);
		}
	}

	private static void update(MinecraftServer server, WorkSession session) {
		var player = server.getPlayerList().getPlayer(session.worker);
		if (player == null) {
			finish(server, session, Phase.CANCELLED);
			return;
		}
		if (!player.isAlive()) {
			finish(server, session, Phase.DIED);
			return;
		}
		if (player.isSpectator() || !session.core.dimension().equals(player.level().dimension())) {
			finish(server, session, Phase.CANCELLED);
			return;
		}

		var level = player.level();
		var now = level.getGameTime();
		var data = FacilitySavedData.get(server);
		if (data.facility(session.facility).filter(FacilitySavedData.Facility::shiftActive).isEmpty()) {
			finish(server, session, Phase.SHIFT_ENDED);
			return;
		}

		var core = coreAt(level, session.core, session.unit);
		var target = target(level, session);
		if (!validSpecimen(data, session, core, target)) {
			finish(server, session, Phase.CANCELLED);
			return;
		}

		var room = core.refreshRoom(level);
		boolean validRoom = validRoom(room, player, target);
		if (!session.active()) {
			if (session.queuedExpired(now)
					|| !session.wasInside(player.blockPosition()) && !nearEntry(player, session.entranceDoors)) {
				finish(server, session, Phase.CANCELLED);
			} else if (validRoom) {
				data.clearMeltdown(session.specimen);
				session.start(room);
				send(player, session, Phase.ACTIVE, target);
			}
			return;
		}

		if (validRoom) {
			advance(server, player, session, room, target);
		} else if (!session.wasInside(player.blockPosition())) {
			finish(server, session, Phase.LEFT);
		} else if (!sealed(room.status()) && openDoorNear(player, session.entranceDoors)
				&& (target == null || session.wasInside(target.blockPosition()))) {
			if (session.pause()) {
				send(player, session, Phase.ACTIVE, null);
			}
		} else {
			finish(server, session, Phase.CANCELLED);
		}
	}

	private static void advance(MinecraftServer server, ServerPlayer player, WorkSession session,
	                            ContainmentRoomSnapshot room, @Nullable LivingEntity target) {
		session.acceptRoom(room);
		var before = session.snapshot(Phase.ACTIVE, target);
		boolean complete = session.tick(player, target);
		if (!player.isAlive()) {
			finish(server, session, Phase.DIED);
		} else if (complete) {
			finish(server, session, Phase.COMPLETED);
		} else {
			var after = session.snapshot(Phase.ACTIVE, target);
			if (before.paused() || before.opportunity() != after.opportunity()
					|| before.positiveBoxes() != after.positiveBoxes() || before.negativeBoxes() != after.negativeBoxes()
					|| after.elapsedTicks() % HUD_SYNC_INTERVAL == 0) {
				ContainmentSync.work(player, after);
			}
		}
	}

	private static void finish(MinecraftServer server, WorkSession session, Phase phase) {
		if (!sessions(server).remove(session.worker, session)) {
			return;
		}

		var player = server.getPlayerList().getPlayer(session.worker);
		if (phase == Phase.COMPLETED || phase == Phase.LEFT) {
			var data = FacilitySavedData.get(server);
			if (data.trySettleWork(session.facility, session.unit, session.specimen, session.expected.claimVersion(),
					session.positive(), session.counterDelta())) {
				session.grow();
				if (data.specimen(session.facility, session.specimen).filter(specimen -> specimen.qliphoth() == 0).isPresent()
						&& data.triggerBreach(session.specimen, server.overworld().getGameTime())) {
					ContainmentEvents.onBreach(server, session.specimen);
				}
			} else {
				phase = Phase.CANCELLED;
			}
		}

		if (player != null) {
			send(player, session, phase, null);
		}
	}

	private static void send(ServerPlayer player, WorkSession session, Phase phase, @Nullable LivingEntity target) {
		ContainmentSync.work(player, session.snapshot(phase, target));
	}

	private static Map<UUID, WorkSession> sessions(MinecraftServer server) {
		var sessions = SERVERS.get(server);
		return sessions == null ? Map.of() : sessions;
	}

	private static ContainmentCoreBlockEntity coreAt(ServerLevel level, GlobalPos position, UUID unit) {
		return position != null && position.dimension().equals(level.dimension()) && level.isLoaded(position.pos())
				&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core && unit.equals(core.unitId())
				? core : null;
	}

	private static boolean validRoom(ContainmentRoomSnapshot room, ServerPlayer player, @Nullable LivingEntity target) {
		return sealed(room.status()) && room.interiorPositions().contains(player.blockPosition())
				&& (target == null || room.interiorPositions().contains(target.blockPosition()));
	}

	private static boolean validSpecimen(FacilitySavedData data, WorkSession session,
	                                     @Nullable ContainmentCoreBlockEntity core, @Nullable LivingEntity target) {
		var specimen = data.specimen(session.facility, session.specimen).orElse(null);
		return core != null && Objects.equals(core.facilityId(), session.facility)
				&& Objects.equals(core.specimenId(), session.specimen) && specimen != null
				&& specimen.state() == SpecimenState.CONTAINED && specimen.claimVersion() == session.expected.claimVersion()
				&& specimen.unitId().filter(session.unit::equals).isPresent()
				&& specimen.unit().filter(session.core::equals).isPresent()
				&& (session.definition.entityType().isEmpty() ? specimen.entity().isEmpty() : target != null);
	}

	private static boolean nearEntry(ServerPlayer player, Set<BlockPos> doors) {
		return doors.stream().anyMatch(door -> player.distanceToSqr(door.getCenter()) <= QUEUE_RANGE_SQUARED);
	}

	private static boolean openDoorNear(ServerPlayer player, Set<BlockPos> doors) {
		for (var position : doors) {
			if (player.distanceToSqr(position.getCenter()) > 9 || !player.level().isLoaded(position)) {
				continue;
			}
			var state = player.level().getBlockState(position);
			if (state.getBlock() instanceof IContainmentDoorBlock door && door.isOpen(state)) {
				return true;
			}
		}
		return false;
	}

	private static boolean sealed(ContainmentRoomStatus status) {
		return status == ContainmentRoomStatus.SEALED_STABLE || status == ContainmentRoomStatus.SEALED_UNSTABLE;
	}

	private static @Nullable LivingEntity target(ServerLevel level, WorkSession session) {
		var target = session.expected.entity().map(level::getEntity).orElse(null);
		return target instanceof LivingEntity living && living.isAlive() ? living : null;
	}
}
