package org.unitego.lobecorp.world.containment.data;

import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpecimenOwnershipTest {
	private final UUID first = UUID.randomUUID();
	private final UUID second = UUID.randomUUID();
	private final UUID specimenId = UUID.randomUUID();
	private final ResourceKey<AbnormalityDefinition> species = ResourceKey.create(LcRegistrieKeys.ABNORMALITY,
			Identifier.withDefaultNamespace("ownership_test"));
	private final FacilitySavedData ledger = new FacilitySavedData();

	SpecimenOwnershipTest() {
		ledger.createFacility(first, UUID.randomUUID());
		ledger.createFacility(second, UUID.randomUUID());
		assertTrue(ledger.findSpecimenFacility(specimenId).isEmpty());
		assertTrue(ledger.addSpecimen(first, specimenId, new SpecimenData(species, SpecimenState.WILD_EGG_SHELL,
				1, 1, Optional.empty(), Optional.empty(), Optional.empty(), 0, 0, 100, 0)));
	}

	@Test
	void transferChecksVersionKeepsSnapshotsAndSurvivesReload() {
		var original = ledger.facility(first).orElseThrow();
		var snapshot = original.specimens();
		var specimen = original.specimen(specimenId).orElseThrow();
		assertFalse(ledger.addSpecimen(second, specimenId, specimen));
		assertFalse(ledger.tryTransferSpecimen(first, second, specimenId, specimen.state(), 0, specimen));
		assertEquals(first, ledger.findSpecimenFacility(specimenId).orElseThrow());
		assertTrue(ledger.tryTransferSpecimen(first, second, specimenId, specimen.state(), specimen.claimVersion(), specimen));
		assertSame(specimen, snapshot.get(specimenId));
		assertFalse(original.hasSpecies(species));
		assertTrue(ledger.facility(second).orElseThrow().hasSpecies(species));
		assertEquals(second, ledger.findSpecimenFacility(specimenId).orElseThrow());

		var encoded = FacilitySavedData.CODEC.encodeStart(NbtOps.INSTANCE, ledger).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
		assertEquals(second, restored.findSpecimenFacility(specimenId).orElseThrow());
		assertEquals(ledger.revision(), restored.revision());
	}

	@Test
	void singleAndBatchExpirationReleaseIdsWithoutChangingSlotCounts() {
		var specimen = ledger.specimen(first, specimenId).orElseThrow();
		ledger.expireWildShell(first, specimenId, specimen.claimVersion(), 99);
		assertEquals(first, ledger.findSpecimenFacility(specimenId).orElseThrow());
		ledger.expireWildShell(first, specimenId, specimen.claimVersion(), 100);
		assertTrue(ledger.findSpecimenFacility(specimenId).isEmpty());
		assertTrue(ledger.addSpecimen(second, specimenId, specimen));
		var revision = ledger.revision();
		assertEquals(0, ledger.purgeExpiredWildSlots(100));
		assertEquals(revision + 1, ledger.revision());
		assertTrue(ledger.findSpecimenFacility(specimenId).isEmpty());
	}
}
