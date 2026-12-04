package org.unitego.lobecorp.network.containment;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class StationRowsTest {
	@Test
	public void emptyFacilityStationViewsRoundTripWithRealRows() {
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
			var rows = StationRows.create(player, BlockPos.ZERO, view, null, tab, 0, false);
			var snapshot = roundTrip(new ContainmentStationPayload(UUID.randomUUID(), 0, true, true, kind, tab, rows.rows(0)));
			assertEquals(tab, snapshot.tab());
			assertEquals(kind, snapshot.kind());
			var contents = snapshot.rows().stream()
					.map(row -> assertInstanceOf(TranslatableContents.class, row.text().getContents())).toList();
			var keys = contents.stream().map(TranslatableContents::getKey).toList();
			switch (kind) {
				case TERMINAL -> {
					assertEquals(List.of(ContainmentUiTranslationKeys.UNIT_NUMBER, ContainmentUiTranslationKeys.NO_SPECIMEN), keys);
					assertEquals(unitId.toString(), contents.getFirst().getArgs()[0]);
				}
				case CONTROL_CONSOLE -> assertTrue(keys.contains(ContainmentUiTranslationKeys.START_SHIFT));
				case RESEARCH_BENCH -> assertTrue(keys.contains(ContainmentUiTranslationKeys.NO_BLUEPRINTS));
			}
		}
	}

	@Test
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
				var rows = StationRows.create(mock(ServerPlayer.class), BlockPos.ZERO, view, null, tab, 0, false);
				var snapshot = roundTrip(new ContainmentStationPayload(UUID.randomUUID(), 0, true, true, view.kind(), tab, rows.rows(0)));
				assertEquals(tab, snapshot.tab());
				var text = snapshot.rows().stream().map(row -> row.text().getContents())
						.filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
						.filter(contents -> contents.getKey().equals(ContainmentUiTranslationKeys.EXTRACTION_START))
						.findFirst().orElseThrow();
				assertEquals(47, text.getArgs()[0]);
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
	public void emptyRowsKeepTheFirstPageAvailable() {
		var rows = new StationRows();

		assertEquals(0, rows.page(10));
		assertTrue(rows.rows(0).isEmpty());
	}

	@Test
	public void laterActionsAreReachableOnlyFromTheirPage() {
		var rows = new StationRows();
		int lastAction = ContainmentStationPayload.MAX_ROWS + 1;
		for (int action = 0; action < lastAction; action++) {
			rows.button("test.containment.action", false, (player, argument) -> true);
		}

		int lastPage = rows.page(Integer.MAX_VALUE);
		assertTrue(lastPage > 0);
		assertTrue(rows.rows(0).size() <= ContainmentStationPayload.MAX_ROWS);
		assertTrue(rows.rows(lastPage).size() <= ContainmentStationPayload.MAX_ROWS);
		assertNull(rows.action(0, lastAction));
		assertNotNull(rows.action(lastPage, lastAction));
		assertNull(rows.action(lastPage, 1));
	}
}
