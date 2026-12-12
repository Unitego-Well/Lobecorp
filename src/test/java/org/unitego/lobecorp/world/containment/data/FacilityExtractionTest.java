package org.unitego.lobecorp.world.containment.data;

import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FacilityExtractionTest {
	private static final List<ResourceKey<AbnormalityDefinition>> KEYS = List.of(
			key("one"), key("two"), key("three"), key("four"));
	private static final long COST = 30;

	@Test
	public void filtersDuplicatesAndLimitsChoicesToThree() {
		for (int count : List.of(0, 1, 2, 4)) {
			var fixture = new Fixture();
			var choices = KEYS.subList(0, count);
			var candidates = new ArrayList<>(choices);
			candidates.addAll(choices);
			assertEquals(count > 0, fixture.start(candidates));
			assertEquals(Math.min(count, 3), new HashSet<>(fixture.facility().extractionChoices()).size());
			assertEquals(count == 0 ? 100 : 70, fixture.facility().settledEnergy());
		}
	}

	@Test
	public void chargesOnceAndClaimsOneRegisteredEggWithRevision() {
		var fixture = new Fixture();
		assertTrue(fixture.start(KEYS));
		var choices = fixture.facility().extractionChoices();
		long revision = fixture.facility().extractionRevision();
		assertTrue(fixture.start(KEYS));
		assertEquals(choices, fixture.facility().extractionChoices());
		assertEquals(70, fixture.facility().settledEnergy());
		assertTrue(fixture.data.selectExtraction(fixture.id, 0, revision - 1).isEmpty());
		assertTrue(fixture.data.selectExtraction(fixture.id, choices.size(), revision).isEmpty());

		var egg = fixture.data.selectExtraction(fixture.id, 0, revision).orElseThrow();
		var specimen = fixture.data.specimen(fixture.id, egg.specimenId()).orElseThrow();
		assertEquals(choices.getFirst(), specimen.definition());
		assertEquals(SpecimenState.DORMANT_EGG, specimen.state());
		assertEquals(specimen.claimVersion(), egg.claimVersion());
		assertTrue(fixture.data.selectExtraction(fixture.id, 0, revision).isEmpty());
	}

	@Test
	public void restoresPoolAndRefundsMissingDefinitionsOnlyOnce() {
		var fixture = new Fixture();
		fixture.start(KEYS);
		var nbt = FacilitySavedData.CODEC.encodeStart(NbtOps.INSTANCE, fixture.data).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow();
		var facility = restored.facility(fixture.id).orElseThrow();
		assertEquals(fixture.facility().extractionChoices(), facility.extractionChoices());
		assertEquals(fixture.facility().extractionRevision(), facility.extractionRevision());
		assertEquals(70, facility.settledEnergy());
		restored.refundMissingExtraction(fixture.id);
		restored.refundMissingExtraction(fixture.id);
		assertEquals(100, facility.settledEnergy());
		assertTrue(facility.extractionChoices().isEmpty());
	}

	private static ResourceKey<AbnormalityDefinition> key(String name) {
		return ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace(name));
	}

	private static class Fixture {
		private final UUID id = UUID.randomUUID();
		private final FacilitySavedData data;

		private Fixture() {
			var definition = new AbnormalityDefinition(Optional.empty(), DangerLevel.ZAYIN,
					new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 10, 1, Map.of(), List.of(), false);
			data = new FacilitySavedData(species -> KEYS.contains(species) ? definition : null);
			data.createFacility(id, UUID.randomUUID());
			data.beginShift(id, 100, 0, 20);
			data.recordPositiveBoxes(id, KEYS.getFirst(), 100);
			data.settleShift(id);
		}

		private boolean start(List<ResourceKey<AbnormalityDefinition>> keys) {
			return data.startExtraction(id, keys, COST, RandomSource.create(724));
		}

		private FacilitySavedData.Facility facility() {
			return data.facility(id).orElseThrow();
		}
	}
}
