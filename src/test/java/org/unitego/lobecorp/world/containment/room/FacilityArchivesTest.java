package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.encounter.archive.ArchiveEncounter.Mode;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import com.mojang.serialization.JsonOps;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacilityArchivesTest {
	@Test
	void firstStartAttemptClearsStaleReloadedArchiveWithoutClearingTheOrdeal() {
		var ledger = new FacilitySavedData();
		var facility = UUID.randomUUID();
		var archive = UUID.randomUUID();
		var ordeal = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.beginShift(facility, 1, 0, 20);
		assertTrue(ledger.markOrdealStarted(facility, ordeal));
		assertTrue(ledger.markArchiveStarted(facility, archive));
		var saved = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		var view = restored.facility(facility).orElseThrow();
		assertTrue(FacilityArchives.hasActiveArchive(restored, view, archive::equals));
		assertFalse(FacilityArchives.hasActiveArchive(restored, view, ignored -> false));
		assertTrue(restored.markArchiveStarted(facility, UUID.randomUUID()));
		assertEquals(ordeal, view.activeOrdealId().orElseThrow());
	}

	@Test
	void modesHaveDistinctRoutesAndRejectUnavailableInvestigationPoints() {
		var memory = FacilityArchives.request(BlockPos.ZERO, Direction.NORTH, Mode.MEMORY);
		var trace = FacilityArchives.request(BlockPos.ZERO, Direction.NORTH, Mode.TRACE);
		var mirror = FacilityArchives.request(BlockPos.ZERO, Direction.NORTH, Mode.MIRROR);
		assertTrue(memory.waypoints().isEmpty());
		assertEquals(1, trace.waypoints().size());
		assertTrue(mirror.durationTicks() > trace.durationTicks());
		assertTrue(trace.durationTicks() > memory.durationTicks());
		assertTrue(mirror.start().distanceTo(mirror.end()) > memory.start().distanceTo(memory.end()));
		var waypoint = BlockPos.containing(trace.waypoints().getFirst());
		assertTrue(FacilityArchives.validPath(trace, position -> true));
		assertFalse(FacilityArchives.validPath(trace, position -> !position.equals(waypoint)));
	}

	@Test
	void legacyOwnershipCanOnlyBeClaimedOnceAndOnlyByArchiveBlocks() {
		var owner = UUID.randomUUID();
		var facility = UUID.randomUUID();
		var terminal = new FacilityStationBlockEntity(BlockPos.ZERO, LcBlocks.SPECIAL_ARCHIVE_TERMINAL.get().defaultBlockState());
		assertTrue(terminal.claimLegacyArchive(owner, facility));
		assertEquals(owner, terminal.owner());
		assertEquals(facility, terminal.binding());
		assertFalse(terminal.claimLegacyArchive(UUID.randomUUID(), UUID.randomUUID()));
		var ordinary = new FacilityStationBlockEntity(BlockPos.ZERO, LcBlocks.WORK_TERMINAL.get().defaultBlockState());
		assertFalse(ordinary.claimLegacyArchive(owner, facility));
	}
}
