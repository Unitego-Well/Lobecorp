package org.unitego.lobecorp.world.containment;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacilitySpecialEventsTest {
	private static final GlobalPos OVERWORLD = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
	private static final GlobalPos NETHER = GlobalPos.of(Level.NETHER, BlockPos.ZERO);

	@Test
	void threeBirdsChooseStableIdsAndOnlyPayAfterThreeSuccessfulSuppressions() {
		var ledger = ledger();
		var facility = createFacility(ledger);
		var other = createFacility(ledger);
		var unit = UUID.randomUUID();
		ledger.registerUnit(unit, facility, OVERWORLD);
		var lowest = new UUID(0, 1);
		var duplicate = new UUID(Long.MIN_VALUE, 1);
		var big = UUID.randomUUID();
		var judgement = UUID.randomUUID();
		addAndBreach(ledger, facility, lowest, AbnormalityCatalogEntries.PUNISHING_BIRD, OVERWORLD, unit);
		addAndBreach(ledger, facility, duplicate, AbnormalityCatalogEntries.PUNISHING_BIRD, OVERWORLD, unit);
		addAndBreach(ledger, facility, big, AbnormalityCatalogEntries.BIG_BIRD, OVERWORLD, unit);
		addAndBreach(ledger, other, UUID.randomUUID(), AbnormalityCatalogEntries.JUDGEMENT_BIRD, OVERWORLD, unit);
		addAndBreach(ledger, facility, UUID.randomUUID(), AbnormalityCatalogEntries.JUDGEMENT_BIRD, NETHER, unit);
		assertTrue(ledger.facility(facility).orElseThrow().threeBirds().isEmpty());
		assertTrue(ledger.facility(other).orElseThrow().threeBirds().isEmpty());
		addAndBreach(ledger, facility, judgement, AbnormalityCatalogEntries.JUDGEMENT_BIRD, OVERWORLD, unit);
		assertEquals(List.of(lowest, big, judgement), ledger.facility(facility).orElseThrow().threeBirds().orElseThrow().specimens());
		assertTrue(recall(ledger, facility, duplicate));
		assertEquals(3, remaining(ledger, facility));
		assertTrue(recall(ledger, facility, lowest));
		assertFalse(recall(ledger, facility, lowest));
		assertEquals(2, remaining(ledger, facility));

		var encoded = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
		var loaded = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(2, remaining(loaded, facility));
		assertTrue(loaded.queueShell(facility, big, big, OVERWORLD, 10));
		assertFalse(loaded.queueShell(facility, big, big, OVERWORLD, 10));
		assertEquals(1, remaining(loaded, facility));
		assertEquals(0, points(loaded, facility));
		assertTrue(recall(loaded, facility, judgement));
		assertFalse(recall(loaded, facility, judgement));
		var result = loaded.facility(facility).orElseThrow();
		assertTrue(result.threeBirds().isEmpty());
		assertEquals(30, points(loaded, facility));
		assertEquals(0, points(loaded, other));
		assertEquals(0, result.pendingShiftEnergy());
		assertEquals(0, result.settledEnergy());
	}

	@Test
	void birdsMustShareTheirCurrentDimensionAndArrivalDoesNotReplaceTheirClaims() {
		var ledger = ledger();
		var facility = createFacility(ledger);
		var unit = UUID.randomUUID();
		ledger.registerUnit(unit, facility, OVERWORLD);
		var punishing = UUID.randomUUID();
		var big = UUID.randomUUID();
		var judgement = UUID.randomUUID();
		addAndBreach(ledger, facility, punishing, AbnormalityCatalogEntries.PUNISHING_BIRD, OVERWORLD, unit);
		addAndBreach(ledger, facility, big, AbnormalityCatalogEntries.BIG_BIRD, OVERWORLD, unit);
		var claim = ledger.specimen(facility, big).orElseThrow().claimVersion();
		assertTrue(ledger.updateBreachedPosition(big, UUID.randomUUID(), NETHER).isEmpty());
		assertEquals(Optional.of(OVERWORLD), ledger.specimen(facility, big).orElseThrow().lastPosition());
		assertTrue(ledger.updateBreachedPosition(big, big, NETHER).isEmpty());
		assertEquals(Optional.of(NETHER), ledger.specimen(facility, big).orElseThrow().lastPosition());
		assertEquals(claim, ledger.specimen(facility, big).orElseThrow().claimVersion());
		addAndBreach(ledger, facility, judgement, AbnormalityCatalogEntries.JUDGEMENT_BIRD, OVERWORLD, unit);
		assertTrue(ledger.facility(facility).orElseThrow().threeBirds().isEmpty());
		assertEquals(Optional.of(facility), ledger.updateBreachedPosition(big, big, OVERWORLD));
		assertEquals(3, remaining(ledger, facility));
		assertTrue(ledger.recallBreachedSpecimen(facility, big, big, claim, OVERWORLD, 1));
		assertEquals(2, remaining(ledger, facility));
	}

	@Test
	void breakingACoreOrTerminatingAShiftClosesTheEventWithoutRewards() {
		var ledger = ledger();
		var facility = createFacility(ledger);
		var unit = UUID.randomUUID();
		ledger.registerUnit(unit, facility, OVERWORLD);
		addTrio(ledger, facility, unit);
		ledger.unregisterUnit(unit);
		assertTrue(ledger.facility(facility).orElseThrow().threeBirds().isEmpty());
		assertEquals(0, points(ledger, facility));

		var emergency = createFacility(ledger);
		var emergencyUnit = UUID.randomUUID();
		ledger.registerUnit(emergencyUnit, emergency, GlobalPos.of(Level.OVERWORLD, new BlockPos(20, 0, 0)));
		assertTrue(ledger.beginShift(emergency, 10, 0, 100));
		addTrio(ledger, emergency, emergencyUnit);
		assertEquals(3, ledger.terminateWithPenalty(emergency, 1).size());
		assertTrue(ledger.facility(emergency).orElseThrow().threeBirds().isEmpty());
		assertEquals(0, points(ledger, emergency));
	}

	@Test
	void swanCooldownPersistsWithoutChangingClaimAndMeleeExcludesIndirectAndRetaliation() {
		var ledger = ledger();
		var facility = createFacility(ledger);
		var unit = UUID.randomUUID();
		ledger.registerUnit(unit, facility, OVERWORLD);
		var swan = UUID.randomUUID();
		add(ledger, facility, swan, AbnormalityCatalogEntries.DREAM_OF_A_BLACK_SWAN, OVERWORLD, unit);
		assertFalse(ledger.tryStartSwanRetaliation(swan, swan, 10, 40));
		assertTrue(ledger.triggerBreach(swan, 10));
		var claim = ledger.specimen(facility, swan).orElseThrow().claimVersion();
		assertFalse(ledger.tryStartSwanRetaliation(swan, UUID.randomUUID(), 10, 40));
		assertTrue(ledger.tryStartSwanRetaliation(swan, swan, 10, 40));
		assertFalse(ledger.tryStartSwanRetaliation(swan, swan, 49, 40));
		var saved = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
		var loaded = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertEquals(50, loaded.specimen(facility, swan).orElseThrow().behavior().swanCooldownUntil());
		assertTrue(loaded.tryStartSwanRetaliation(swan, swan, 50, 40));
		assertTrue(loaded.recallBreachedSpecimen(facility, swan, swan, claim, OVERWORLD, 51));

		var defender = mock(LivingEntity.class);
		var attacker = mock(LivingEntity.class);
		var attack = mock(DamageSource.class);
		when(attack.getEntity()).thenReturn(attacker);
		when(attack.getDirectEntity()).thenReturn(attacker);
		when(attack.is(DamageTypes.MOB_ATTACK)).thenReturn(true);
		assertTrue(FacilitySpecialEvents.directMelee(attack, defender));
		assertFalse(FacilitySpecialEvents.directMelee(attack, attacker));
		when(attack.getDirectEntity()).thenReturn(mock(Entity.class));
		assertFalse(FacilitySpecialEvents.directMelee(attack, defender));
		when(attack.getDirectEntity()).thenReturn(attacker);
		when(attack.is(DamageTypeTags.IS_PROJECTILE)).thenReturn(true);
		assertFalse(FacilitySpecialEvents.directMelee(attack, defender));
		when(attack.is(DamageTypeTags.IS_PROJECTILE)).thenReturn(false);
		when(attack.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(true);
		assertFalse(FacilitySpecialEvents.directMelee(attack, defender));
		when(attack.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(false);
		when(attack.is(LcDamageTypes.WORK_RETALIATION.key(LcDamageType.SPIRIT))).thenReturn(true);
		assertFalse(FacilitySpecialEvents.directMelee(attack, defender));
		assertFalse(FacilitySpecialEvents.directMelee(mock(DamageSource.class), defender));
	}

	@Test
	void onlyDistinctCompletedWorkersConvertPlagueDoctorInPlace() {
		var ledger = ledger();
		var facility = createFacility(ledger);
		var unit = UUID.randomUUID();
		var doctor = UUID.randomUUID();
		ledger.registerUnit(unit, facility, OVERWORLD);
		assertTrue(ledger.beginShift(facility, 10, 0, 100));
		add(ledger, facility, doctor, AbnormalityCatalogEntries.PLAGUE_DOCTOR, OVERWORLD, unit);

		var worker = UUID.randomUUID();
		assertTrue(settle(ledger, facility, unit, doctor, null));
		for (int attempt = 0; attempt < 3; attempt++) {
			assertTrue(settle(ledger, facility, unit, doctor, worker));
		}
		var current = ledger.specimen(facility, doctor).orElseThrow();
		assertEquals(1, current.behavior().blessedWorkers().size());
		var attempts = new SpecimenData(AbnormalityCatalogEntries.WHITENIGHT, current.state(), 3, 1, current.unit(),
				current.entity(), current.lastPosition(), 0, 0, 0, 0).withUnitId(unit);
		assertFalse(ledger.tryTransferSpecimen(facility, facility, doctor, current.state(), current.claimVersion(), attempts));
		assertFalse(ledger.trySettleWork(facility, unit, doctor, current.claimVersion() - 1, 0, 0, 0, false, UUID.randomUUID()));

		for (int nextWorker = 1; nextWorker < 12; nextWorker++) {
			assertEquals(AbnormalityCatalogEntries.PLAGUE_DOCTOR, ledger.specimen(facility, doctor).orElseThrow().definition());
			assertTrue(settle(ledger, facility, unit, doctor, UUID.randomUUID()));
		}
		var converted = ledger.specimen(facility, doctor).orElseThrow();
		assertEquals(AbnormalityCatalogEntries.WHITENIGHT, converted.definition());
		assertEquals(SpecimenState.CONTAINED, converted.state());
		assertEquals(Optional.of(unit), converted.unitId());
		assertEquals(Optional.of(doctor), converted.entity());
		assertEquals(3, converted.qliphoth());
		assertEquals(12, converted.behavior().blessedWorkers().size());
		assertEquals(15, ledger.facility(facility).orElseThrow().research(AbnormalityCatalogEntries.PLAGUE_DOCTOR).points());
		assertEquals(0, ledger.facility(facility).orElseThrow().research(AbnormalityCatalogEntries.WHITENIGHT).points());
	}

	private static TestLedger ledger() {
		var definition = mock(AbnormalityDefinition.class);
		when(definition.boxCount()).thenReturn(10);
		when(definition.canBreach()).thenReturn(true);
		when(definition.qliphothLimit()).thenReturn(3);
		return new TestLedger(definition);
	}

	private static final class TestLedger extends FacilitySavedData {
		private TestLedger(AbnormalityDefinition definition) {
			super(key -> definition);
		}

		private List<UUID> terminateWithPenalty(UUID facility, long gameTime) {
			return terminateShift(facility, gameTime, 1);
		}
	}

	private static UUID createFacility(FacilitySavedData ledger) {
		var id = UUID.randomUUID();
		assertTrue(ledger.createFacility(id, UUID.randomUUID()));
		return id;
	}

	private static void addTrio(FacilitySavedData ledger, UUID facility, UUID unit) {
		for (var species : List.of(AbnormalityCatalogEntries.PUNISHING_BIRD, AbnormalityCatalogEntries.BIG_BIRD,
				AbnormalityCatalogEntries.JUDGEMENT_BIRD)) {
			addAndBreach(ledger, facility, UUID.randomUUID(), species, OVERWORLD, unit);
		}
		assertEquals(3, remaining(ledger, facility));
	}

	private static void addAndBreach(FacilitySavedData ledger, UUID facility, UUID id,
	                                 ResourceKey<AbnormalityDefinition> species, GlobalPos position, UUID unit) {
		add(ledger, facility, id, species, position, unit);
		assertTrue(ledger.triggerBreach(id, 0));
	}

	private static void add(FacilitySavedData ledger, UUID facility, UUID id, ResourceKey<AbnormalityDefinition> species,
	                        GlobalPos position, UUID unit) {
		assertTrue(ledger.addSpecimen(facility, id, new SpecimenData(species, SpecimenState.CONTAINED, 1, 1,
				Optional.of(position), Optional.of(id), Optional.of(position), 0, 0, 0, 0).withUnitId(unit)));
	}

	private static boolean recall(FacilitySavedData ledger, UUID facility, UUID specimen) {
		return ledger.recallBreachedSpecimen(facility, specimen, specimen,
				ledger.specimen(facility, specimen).orElseThrow().claimVersion(), OVERWORLD, 0);
	}

	private static boolean settle(FacilitySavedData ledger, UUID facility, UUID unit, UUID specimen, UUID worker) {
		return ledger.trySettleWork(facility, unit, specimen, ledger.specimen(facility, specimen).orElseThrow().claimVersion(),
				1, 0, 0, false, worker);
	}

	private static long points(FacilitySavedData ledger, UUID facility) {
		return ledger.facility(facility).orElseThrow().research(AbnormalityCatalogEntries.APOCALYPSE_BIRD).points();
	}

	private static int remaining(FacilitySavedData ledger, UUID facility) {
		return ledger.facility(facility).orElseThrow().threeBirds().orElseThrow().remaining();
	}
}
