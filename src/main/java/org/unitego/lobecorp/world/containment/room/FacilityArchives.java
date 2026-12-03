package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.encounter.Encounters;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.util.horde.HordeSamplingUtil;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.encounter.archive.ArchiveEncounter;
import org.unitego.lobecorp.world.encounter.archive.ArchiveEncounter.Mode;
import org.unitego.lobecorp.world.horde.HordeSavedData;
import org.unitego.lobecorp.world.horde.HordeStartRequest;
import org.unitego.lobecorp.world.horde.HordeStopMode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class FacilityArchives {
	private FacilityArchives() {}

	public static boolean hasHistory(FacilitySavedData.Facility facility) {
		return facility.researchEntries().values().stream().anyMatch(research -> !research.archiveStages().isEmpty());
	}

	public static boolean start(ServerPlayer player, BlockPos station, Mode mode) {
		var view = FacilityStations.matching(player, station, FacilityStations.Kind.SPECIAL_ARCHIVE);
		if (view == null) {
			return false;
		}
		var level = player.level();
		var server = level.getServer();
		var ledger = FacilitySavedData.get(server);
		var events = HordeSavedData.get(server).events();
		if (hasActiveArchive(ledger, view.facility(), id -> {
			var event = events.get(id);
			return event != null && Encounters.get(event.profile()) instanceof ArchiveEncounter;
		}) || mode == Mode.MEMORY && !hasHistory(view.facility())) {
			return false;
		}
		var inventory = player.getInventory();
		var materials = mode == Mode.TRACE
				? FacilityStations.allocateMaterials(inventory, new HashMap<>(Map.of(LcItems.ANOMALY_TRACE_CARRIER.get(), 1L)))
				: Map.<Integer, Integer>of();
		if (materials == null) {
			return false;
		}
		for (var direction : Direction.Plane.HORIZONTAL) {
			var request = request(station, direction, mode);
			if (!validPath(request, position -> available(level, position))) {
				continue;
			}
			var result = Encounters.start(level, mode.id(), request);
			if (!result.started()) {
				continue;
			}
			if (!ledger.markArchiveStarted(view.facilityId(), result.eventId())) {
				Hordes.stop(server, result.eventId(), HordeStopMode.CLEAR);
				return false;
			}
			materials.forEach((slot, count) -> inventory.removeItem(slot, count));
			if (!materials.isEmpty()) {
				inventory.setChanged();
			}
			return true;
		}
		return false;
	}

	static boolean hasActiveArchive(FacilitySavedData ledger, FacilitySavedData.Facility facility,
	                                Predicate<UUID> exists) {
		var id = facility.intake().activeArchive().orElse(null);
		if (id == null) {
			return false;
		}
		if (exists.test(id)) {
			return true;
		}
		ledger.clearArchive(id);
		return false;
	}

	static HordeStartRequest request(BlockPos station, Direction direction, Mode mode) {
		var start = station.relative(direction, 2);
		return switch (mode) {
			case MEMORY -> new HordeStartRequest(start.getCenter(), start.relative(direction, 16).getCenter(),
					List.of(), mode.duration(), mode.width());
			case TRACE -> {
				var waypoint = start.relative(direction, 10).relative(direction.getClockWise(), 4);
				yield new HordeStartRequest(start.getCenter(), waypoint.relative(direction, 12).getCenter(),
						List.of(waypoint.getCenter()), mode.duration(), mode.width());
			}
			case MIRROR -> new HordeStartRequest(start.getCenter(), start.relative(direction, 32).getCenter(),
					List.of(), mode.duration(), mode.width());
		};
	}

	static boolean validPath(HordeStartRequest request, Predicate<BlockPos> available) {
		var anchors = new ArrayList<Vec3>();
		anchors.add(request.start());
		anchors.addAll(request.waypoints());
		anchors.add(request.end());
		return HordeSamplingUtil.path(anchors).stream().map(BlockPos::containing).allMatch(available);
	}

	private static boolean available(ServerLevel level, BlockPos position) {
		return level.isLoaded(position) && level.getWorldBorder().isWithinBounds(position)
				&& !level.isOutsideBuildHeight(position);
	}

	public static void reconcile(MinecraftServer server, FacilitySavedData ledger) {
		var events = HordeSavedData.get(server).events();
		for (var id : ledger.activeArchives()) {
			var event = events.get(id);
			if (event == null || !(Encounters.get(event.profile()) instanceof ArchiveEncounter)) {
				ledger.clearArchive(id);
			}
		}
	}
}
