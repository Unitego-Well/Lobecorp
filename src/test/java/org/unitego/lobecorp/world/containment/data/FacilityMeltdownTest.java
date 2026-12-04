package org.unitego.lobecorp.world.containment.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FacilityMeltdownTest {
	private static final int INTERVAL = 2400;
	private static final int DURATION = 1200;
	private static final long PENALTY = 10;
	private static final long START = 100;
	private static final long SCHEDULED = START + INTERVAL;
	private static final long EXPIRES = SCHEDULED + DURATION;
	private static final ResourceKey<AbnormalityDefinition> SPECIES =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("meltdown_test"));

	@Test
	public void schedulesAfterIntervalAndCanBeClearedBeforeExpiry() {
		var fixture = new Fixture(true);
		assertEquals(SCHEDULED, fixture.facility().nextMeltdownGameTime());
		assertTrue(fixture.tick(SCHEDULED - 1).isEmpty());
		assertEquals(0, fixture.specimen().meltdownExpireGameTime());
		fixture.tick(SCHEDULED);
		assertEquals(EXPIRES, fixture.specimen().meltdownExpireGameTime());
		long version = fixture.specimen().claimVersion();

		fixture.ledger.clearMeltdown(fixture.specimenId);
		assertEquals(0, fixture.specimen().meltdownExpireGameTime());
		assertEquals(version, fixture.specimen().claimVersion());
		assertTrue(fixture.tick(EXPIRES).isEmpty());
		assertEquals(1, fixture.specimen().qliphoth());
	}

	@Test
	public void expiryDebitsOnlyPendingEnergyAndBreachesAtZero() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		assertEquals(List.of(fixture.specimenId), fixture.tick(EXPIRES));
		assertEquals(0, fixture.specimen().qliphoth());
		assertEquals(0, fixture.specimen().meltdownExpireGameTime());
		assertEquals(SpecimenState.BREACHED, fixture.specimen().state());
		assertEquals(5, fixture.facility().pendingShiftEnergy());
		assertEquals(20, fixture.facility().settledEnergy());
	}

	@Test
	public void traceExpiryStaysContainedAndCannotCreateAnEntityBinding() {
		var fixture = new Fixture(false);
		fixture.tick(SCHEDULED);
		assertTrue(fixture.tick(EXPIRES).isEmpty());
		assertEquals(SpecimenState.CONTAINED, fixture.specimen().state());
		assertEquals(0, fixture.specimen().qliphoth());
		assertTrue(fixture.specimen().entity().isEmpty());
		assertEquals(5, fixture.facility().pendingShiftEnergy());
	}

	@Test
	public void zeroCounterExpiryChargesOnceWithoutBreachOrSuppressorCooldown() {
		var fixture = new Fixture(true, 0);
		var counterZero = new ArrayList<UUID>();
		fixture.tick(SCHEDULED);

		assertTrue(fixture.ledger.tickMeltdowns(EXPIRES, INTERVAL, DURATION, PENALTY,
				counterZero::add, ignored -> true).isEmpty());
		assertTrue(counterZero.isEmpty());
		assertEquals(0, fixture.ledger.suppressorCooldown(fixture.unitId));
		assertEquals(SpecimenState.CONTAINED, fixture.specimen().state());
		assertEquals(0, fixture.specimen().qliphoth());
		assertEquals(0, fixture.specimen().meltdownExpireGameTime());
		assertEquals(5, fixture.facility().pendingShiftEnergy());
		assertTrue(fixture.tick(EXPIRES + 1).isEmpty());
		assertEquals(5, fixture.facility().pendingShiftEnergy());

		assertTrue(fixture.ledger.triggerBreach(fixture.specimenId, EXPIRES + 1));
		assertEquals(SpecimenState.BREACHED, fixture.specimen().state());
		assertEquals(5, fixture.facility().pendingShiftEnergy());
	}

	@Test
	public void emergencyTerminationReturnsOldEntityAndInvalidatesItsBinding() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		fixture.tick(EXPIRES);
		long breachedVersion = fixture.specimen().claimVersion();

		assertEquals(List.of(fixture.entityId), fixture.ledger.terminateShift(fixture.facilityId, EXPIRES, 0));
		assertEquals(SpecimenState.REVIVING, fixture.specimen().state());
		assertEquals(EXPIRES + 200, fixture.specimen().reviveExpireGameTime());
		assertTrue(fixture.specimen().claimVersion() > breachedVersion);
		assertTrue(fixture.ledger.findSpecimenByEntity(fixture.entityId).isEmpty());
		assertEquals(0, fixture.facility().nextMeltdownGameTime());
		assertEquals(0, fixture.facility().pendingShiftEnergy());
		assertFalse(fixture.facility().shiftActive());
	}

	@Test
	public void emergencyTerminationQueuesEggWhenOriginalCoreWasRemoved() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		fixture.tick(EXPIRES);
		fixture.ledger.unregisterUnit(fixture.unitId);

		assertEquals(List.of(fixture.entityId), fixture.ledger.terminateShift(fixture.facilityId, EXPIRES, 0));
		assertEquals(SpecimenState.DORMANT_EGG, fixture.specimen().state());
		assertTrue(fixture.specimen().pendingRecoveryDrop());
		assertTrue(fixture.specimen().unitId().isEmpty());
		assertEquals(Optional.of(fixture.position), fixture.specimen().lastPosition());
	}

	@Test
	public void manualSuppressionStillQueuesShell() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		fixture.tick(EXPIRES);
		assertTrue(fixture.ledger.queueShell(fixture.facilityId, fixture.specimenId, fixture.entityId, fixture.position, EXPIRES));
		assertEquals(SpecimenState.WILD_EGG_SHELL, fixture.specimen().state());
		assertTrue(fixture.specimen().pendingShellSpawn());
	}

	@Test
	public void automaticRecallUsesAbsoluteDeadlineAndRejectsDuplicateDeath() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		fixture.tick(EXPIRES);
		long version = fixture.specimen().claimVersion();
		assertTrue(fixture.ledger.recallBreachedSpecimen(fixture.facilityId, fixture.specimenId, fixture.entityId,
				version, fixture.position, EXPIRES));
		assertEquals(SpecimenState.REVIVING, fixture.specimen().state());
		assertEquals(EXPIRES + 200, fixture.specimen().reviveExpireGameTime());
		assertTrue(fixture.specimen().entity().isEmpty());
		assertTrue(fixture.specimen().claimVersion() > version);
		assertFalse(fixture.ledger.recallBreachedSpecimen(fixture.facilityId, fixture.specimenId, fixture.entityId,
				version, fixture.position, EXPIRES));
	}

	@Test
	public void automaticRecallDropsEggAtDeathPositionWhenOriginalCoreWasReplaced() {
		var fixture = new Fixture(true);
		fixture.tick(SCHEDULED);
		fixture.tick(EXPIRES);
		fixture.ledger.unregisterUnit(fixture.unitId);
		fixture.ledger.registerUnit(UUID.randomUUID(), fixture.facilityId, fixture.position);
		var deathPosition = GlobalPos.of(Level.OVERWORLD, new BlockPos(8, 64, 8));
		assertTrue(fixture.ledger.recallBreachedSpecimen(fixture.facilityId, fixture.specimenId, fixture.entityId,
				fixture.specimen().claimVersion(), deathPosition, EXPIRES));
		assertEquals(SpecimenState.DORMANT_EGG, fixture.specimen().state());
		assertTrue(fixture.specimen().pendingRecoveryDrop());
		assertEquals(Optional.of(deathPosition), fixture.specimen().lastPosition());
	}

	private static class Fixture {
		private final UUID facilityId = UUID.randomUUID();
		private final UUID specimenId = UUID.randomUUID();
		private final UUID entityId = UUID.randomUUID();
		private final UUID unitId = UUID.randomUUID();
		private final GlobalPos position = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
		private final FacilitySavedData ledger;

		private Fixture(boolean physical) {
			this(physical, 1);
		}

		private Fixture(boolean physical, int counter) {
			var definition = new AbnormalityDefinition(physical ? Optional.of(() -> EntityType.ZOMBIE) : Optional.empty(),
					DangerLevel.ZAYIN, new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 20, counter,
					Map.of(), List.of(), false);
			ledger = new FacilitySavedData(key -> SPECIES.equals(key) ? definition : null);
			ledger.createFacility(facilityId, UUID.randomUUID());
			ledger.registerUnit(unitId, facilityId, position);
			ledger.beginShift(facilityId, 20, 0, INTERVAL);
			ledger.recordPositiveBoxes(facilityId, SPECIES, 20);
			ledger.settleShift(facilityId);
			ledger.addSpecimen(facilityId, specimenId, new SpecimenData(SPECIES, SpecimenState.CONTAINED, counter, 1,
					Optional.of(position), physical ? Optional.of(entityId) : Optional.empty(), Optional.empty(), 0, 0, 0, 0)
					.withUnitId(unitId));
			ledger.beginShift(facilityId, 20, START, INTERVAL);
			ledger.recordPositiveBoxes(facilityId, SPECIES, 15);
		}

		private FacilitySavedData.Facility facility() {
			return ledger.facility(facilityId).orElseThrow();
		}

		private SpecimenData specimen() {
			return ledger.specimen(facilityId, specimenId).orElseThrow();
		}

		private List<UUID> tick(long time) {
			return ledger.tickMeltdowns(time, INTERVAL, DURATION, PENALTY);
		}
	}
}
