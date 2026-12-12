package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import org.unitego.lobecorp.api.encounter.Encounters;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;
import org.unitego.lobecorp.world.horde.HordeStartRequest;
import org.unitego.lobecorp.world.horde.HordeStopMode;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public class FacilityOrdeals {
	public static void tick(MinecraftServer server, FacilitySavedData data) {
		if (!ContainmentConfig.ENABLE_MELTDOWN_ORDEALS.get() || Encounters.get(MidnightCleanupEncounter.ID) == null) {
			return;
		}
		tryStart(data, true, ContainmentConfig.ORDEAL_MELTDOWN_THRESHOLD.get(), facility -> start(server, data, facility));
	}

	protected static void tryStart(FacilitySavedData data, boolean enabled, int threshold,
	                               Function<UUID, Optional<UUID>> starter) {
		if (enabled) {
			for (var facility : data.eligibleOrdealFacilities(threshold)) {
				starter.apply(facility).ifPresent(instance -> data.markOrdealStarted(facility, instance));
			}
		}
	}

	private static Optional<UUID> start(MinecraftServer server, FacilitySavedData data, UUID facility) {
		for (var position : data.corePositions(facility)) {
			var level = server.getLevel(position.dimension());
			if (level == null || !level.isLoaded(position.pos())
					|| !(level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core)
					|| !facility.equals(core.facilityId())
					|| !data.unitPosition(core.unitId()).filter(position::equals).isPresent()) {
				continue;
			}
			for (var direction : Direction.Plane.HORIZONTAL) {
				var end = position.pos().relative(direction, 16);
				if (level.isLoaded(end) && level.getWorldBorder().isWithinBounds(end)) {
					var result = Encounters.start(level, MidnightCleanupEncounter.ID,
							HordeStartRequest.between(position.pos().getCenter(), end.getCenter()));
					if (result.started()) {
						return Optional.of(result.eventId());
					}
				}
			}
		}
		return Optional.empty();
	}

	public static void stop(MinecraftServer server, UUID instance) {
		Encounters.stop(server, instance, HordeStopMode.CLEAR);
	}
}
