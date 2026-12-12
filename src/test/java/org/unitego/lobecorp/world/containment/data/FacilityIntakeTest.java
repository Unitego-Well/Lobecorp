package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacilityIntakeTest {
	private static final ResourceKey<AbnormalityDefinition> SPECIES =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("test_visit"));
	private static final AbnormalityDefinition DEFINITION = new AbnormalityDefinition(Optional.empty(), DangerLevel.ZAYIN,
			new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 10, 2, Map.of(), List.of(), false);

	@Test
	void legacyFacilityWithoutIntakeDecodesAndActiveArchivePersistsIndependently() {
		var ledger = new FacilitySavedData(species -> DEFINITION);
		var facility = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		var saved = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow().getAsJsonObject();
		var fields = saved.getAsJsonObject("facilities").getAsJsonObject(facility.toString());
		assertTrue(fields.size() <= 15);
		fields.remove("intake");
		var loaded = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertTrue(loaded.facility(facility).orElseThrow().intake().visit().isEmpty());

		var archive = UUID.randomUUID();
		var ordeal = UUID.randomUUID();
		assertTrue(loaded.beginShift(facility, 10, 0, 20));
		assertTrue(loaded.markOrdealStarted(facility, ordeal));
		assertTrue(loaded.markArchiveStarted(facility, archive));
		assertFalse(loaded.markArchiveStarted(facility, UUID.randomUUID()));

		var persisted = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, loaded).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, persisted).getOrThrow();
		assertEquals(Optional.of(ordeal), restored.facility(facility).orElseThrow().activeOrdealId());
		assertEquals(Optional.of(archive), restored.facility(facility).orElseThrow().intake().activeArchive());
		assertFalse(restored.clearArchive(ordeal));
		assertTrue(restored.clearArchive(archive));
		assertEquals(Optional.of(ordeal), restored.facility(facility).orElseThrow().activeOrdealId());
	}

	@Test
	void onlyOnePendingVisitCanIssueAnEggAndTheLedgerUsesItsClaimVersion() {
		var ledger = new FacilitySavedData(species -> DEFINITION);
		var facility = UUID.randomUUID();
		var unit = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.registerUnit(unit, facility, GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO));
		var visit = new FacilityIntakeState.Visit(UUID.randomUUID(), unit, SPECIES);
		assertFalse(ledger.offerVisit(facility, visit));
		assertTrue(ledger.beginShift(facility, 10, 0, 20));
		assertTrue(ledger.offerVisit(facility, visit));
		assertFalse(ledger.offerVisit(facility, new FacilityIntakeState.Visit(UUID.randomUUID(), unit, SPECIES)));
		assertTrue(ledger.approveVisit(facility, UUID.randomUUID()).isEmpty());
		var egg = ledger.approveVisit(facility, visit.id()).orElseThrow();
		var specimen = ledger.specimen(facility, egg.specimenId()).orElseThrow();
		assertEquals(SPECIES, specimen.definition());
		assertEquals(SpecimenState.DORMANT_EGG, specimen.state());
		assertEquals(specimen.claimVersion(), egg.claimVersion());
		assertTrue(ledger.approveVisit(facility, visit.id()).isEmpty());
		assertFalse(ledger.rejectVisit(facility, visit.id()));
	}
}
