package org.unitego.lobecorp.network.containment;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Entry;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Fact;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Value;
import org.unitego.lobecorp.network.ts.containment.ContainmentStationActionPayload;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class StationRowsTest {
	@Test
	public void emptyFacilityStationViewsRoundTripWithTypedFacts() {
		var facilityId = UUID.randomUUID();
		var unitId = UUID.randomUUID();
		var ledger = new FacilitySavedData();
		ledger.createFacility(facilityId, UUID.randomUUID());
		var player = mock(ServerPlayer.class);
		for (var kind : FacilityStations.Kind.values()) {
			var view = mock(FacilityStations.View.class);
			when(view.kind()).thenReturn(kind);
			when(view.facility()).thenReturn(ledger.facility(facilityId).orElseThrow());
			when(view.unitId()).thenReturn(kind == FacilityStations.Kind.TERMINAL ? unitId : null);
			var tab = ContainmentStationPayload.Tab.OVERVIEW;
			var rows = StationRows.create(player, BlockPos.ZERO, view, null, tab, 0);
			var snapshot = roundTrip(new ContainmentStationPayload(UUID.randomUUID(), 0, true, true, kind, tab,
					false, 0, false, rows.entries(0)));
			assertEquals(tab, snapshot.tab());
			assertEquals(kind, snapshot.kind());
			var facts = snapshot.entries().stream().map(ContainmentStationPayload.Entry::fact).toList();
			switch (kind) {
				case TERMINAL -> {
					assertEquals(List.of(Fact.UNIT_NUMBER, Fact.NO_SPECIMEN), facts);
					assertEquals(List.of(new Value.Unit(unitId)), snapshot.entries().getFirst().values());
				}
				case CONTROL_CONSOLE -> assertTrue(facts.contains(Fact.START_SHIFT));
				case RESEARCH_BENCH -> assertTrue(facts.contains(Fact.NO_BLUEPRINTS));
				case SPECIAL_ARCHIVE -> assertTrue(facts.contains(Fact.ARCHIVE_TRACE));
			}
		}
	}

	@Test
	@Tag("headless-game")
	public void emptyExtractionTabOffersConfiguredExtraction(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			int originalCost = ContainmentConfig.EXTRACTION_COST.get();
			try {
				ContainmentConfig.EXTRACTION_COST.set(47);
				var data = FacilitySavedData.get(server);
				var facility = UUID.randomUUID();
				data.createFacility(facility, UUID.randomUUID());
				var view = mock(FacilityStations.View.class);
				when(view.kind()).thenReturn(FacilityStations.Kind.CONTROL_CONSOLE);
				when(view.facility()).thenReturn(data.facility(facility).orElseThrow());
				var tab = ContainmentStationPayload.Tab.EXTRACTION;
				var rows = StationRows.create(mock(ServerPlayer.class), BlockPos.ZERO, view, null, tab, 0);
				var snapshot = roundTrip(new ContainmentStationPayload(UUID.randomUUID(), 0, true, true, view.kind(),
						tab, false, 0, false, rows.entries(0)));
				assertEquals(tab, snapshot.tab());
				var offer = snapshot.entries().stream().filter(entry -> entry.fact() == Fact.EXTRACTION_START)
						.findFirst().orElseThrow();
				assertEquals(List.of(new Value.Amount(47)), offer.values());
				assertNotNull(rows.action(0, List.of(offer.action()), offer.action(), rows));
			} finally {
				ContainmentConfig.EXTRACTION_COST.set(originalCost);
			}
		}
	}

	private static ContainmentStationPayload roundTrip(ContainmentStationPayload payload) {
		var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			ContainmentStationPayload.STREAM_CODEC.encode(buffer, payload);
			var decoded = ContainmentStationPayload.STREAM_CODEC.decode(buffer);
			assertFalse(buffer.isReadable());
			return decoded;
		} finally {
			buffer.release();
		}
	}

	@Test
	public void emptyFactsKeepTheFirstWindowAvailable() {
		var rows = new StationRows();

		assertTrue(rows.acceptsOffset(0));
		assertFalse(rows.acceptsOffset(ContainmentStationPayload.MAX_ENTRIES));
		assertTrue(rows.entries(0).isEmpty());
	}

	@Test
	public void laterActionsAreReachableOnlyFromTheirPublishedWindow() {
		var rows = new StationRows();
		int limit = ContainmentStationPayload.MAX_ENTRIES;
		int lastAction = limit + 1;
		for (int action = 1; action <= lastAction; action++) {
			rows.offerFor(Fact.VISIT_APPROVE, action, (player, argument) -> true);
		}

		assertTrue(rows.hasMore(0));
		assertFalse(rows.hasMore(1));
		assertFalse(rows.acceptsOffset(2));
		assertTrue(rows.acceptsOffset(1));
		assertEquals(limit, rows.entries(0).size());
		assertEquals(lastAction, rows.entries(1).getFirst().action());
		assertNull(rows.action(0, List.of(lastAction), lastAction, rows));
		assertNotNull(rows.action(1, List.of(lastAction), lastAction, rows));
		assertNull(rows.action(1, List.of(1), 1, rows));
	}

	@Test
	public void recipeAndArchiveGroupsStayTogetherAtPageBoundaries() {
		assertGroupBoundary(ContainmentStationPayload.MAX_ENTRIES,
				new Entry(Fact.RECIPE, 1, 1, List.of()), new Entry(Fact.MATERIAL, 1, 0, List.of()));
		assertGroupBoundary(32, new Entry(Fact.SPECIES, 1, 0, List.of()),
				new Entry(Fact.ARCHIVE_ENTRY, 1, 0, List.of()), new Entry(Fact.UNLOCK, 1, 1, List.of()));
	}

	private static void assertGroupBoundary(int limit, Entry heading, Entry... details) {
		var entries = new ArrayList<Entry>();
		for (int index = 0; index < limit - 1; index++) {
			entries.add(new Entry(Fact.ENERGY, 0, 0, List.of()));
		}
		entries.add(heading);
		entries.addAll(List.of(details));

		var batches = ContainmentStationPayload.batches(entries, limit);
		assertEquals(2, batches.size());
		assertEquals(limit - 1, batches.getFirst().size());
		assertEquals(entries.subList(limit - 1, entries.size()), batches.getLast());
	}

	@Test
	public void oversizedRecipeRepeatsItsHeadingWithoutRepeatingItsAction() {
		var heading = new Entry(Fact.RECIPE, 1, 1, List.of(new Value.Amount(7)));
		var material = new Entry(Fact.MATERIAL, 1, 0, List.of());
		var batches = ContainmentStationPayload.batches(List.of(heading, material, material, material), 3);

		assertEquals(List.of(heading, material, material), batches.getFirst());
		assertEquals(List.of(new Entry(Fact.RECIPE, 1, 0, heading.values()), material), batches.getLast());
	}

	@Test
	public void pageSelectionAndCurrentBusinessTargetBothGateExecution() {
		var published = new StationRows();
		var current = new StationRows();
		var player = mock(ServerPlayer.class);
		var oldVisit = UUID.randomUUID();
		var newVisit = UUID.randomUUID();
		for (int index = 1; index <= 32; index++) {
			published.offerFor(Fact.RECIPE, index, (actor, argument) -> false);
		}
		published.offerFor(Fact.VISIT_APPROVE, oldVisit, (actor, argument) -> false);
		current.offerFor(Fact.VISIT_APPROVE, newVisit, (actor, argument) -> false);
		current.offerFor(Fact.RECIPE, 1, (actor, argument) -> true);

		assertTrue(published.action(0, List.of(1), 1, current).test(player, 0L));
		assertNull(published.action(0, List.of(33), 1, current));
		assertNull(published.action(0, List.of(33), 33, current));
	}

	@Test
	public void pageSelectionPayloadCarriesItsRevisionAndActionSubset() {
		var request = new ContainmentStationActionPayload(UUID.randomUUID(), 4,
				ContainmentStationActionPayload.SELECT_PAGE, 0, List.of(33, 37));
		var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			ContainmentStationActionPayload.STREAM_CODEC.encode(buffer, request);
			assertEquals(request, ContainmentStationActionPayload.STREAM_CODEC.decode(buffer));
			assertFalse(buffer.isReadable());
		} finally {
			buffer.release();
		}
	}
}
