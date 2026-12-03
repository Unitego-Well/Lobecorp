package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.item.component.FacilityLinkerData;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FacilityDoorTest {
	private static final GlobalPos FIRST = pos(1);
	private static final GlobalPos SECOND = pos(2);
	private static final GlobalPos ALARM = pos(3);

	@Test
	public void legacyLinkerPositionDecodesAsCoreSelection() {
		var legacy = GlobalPos.CODEC.encodeStart(JsonOps.INSTANCE, FIRST).getOrThrow();
		var data = FacilityLinkerData.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
		assertEquals(FIRST, data.core());
		assertFalse(data.door());
		var selection = new FacilityLinkerData(SECOND, true);
		var encoded = FacilityLinkerData.CODEC.encodeStart(JsonOps.INSTANCE, selection).getOrThrow();
		assertEquals(selection, FacilityLinkerData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
	}

	@Test
	public void pairedDoorsRoundTripAndReleaseClearsBothDirections() {
		var ledger = new FacilitySavedData();
		var unit = registerUnit(ledger, pos(0));
		ledger.claimDoor(unit, FIRST);
		ledger.claimDoor(unit, SECOND);
		assertFalse(ledger.pairAirlock(unit, FIRST, FIRST));

		var legacy = FacilitySavedData.CODEC.encodeStart(NbtOps.INSTANCE, ledger).getOrThrow();
		assertTrue(FacilitySavedData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow().canOpenDoor(FIRST, partner -> false));
		assertTrue(ledger.pairAirlock(unit, FIRST, SECOND));
		assertFalse(ledger.pairAirlock(unit, SECOND, FIRST));
		var saved = FacilitySavedData.CODEC.encodeStart(NbtOps.INSTANCE, ledger).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
		assertTrue(restored.canOpenDoor(FIRST, SECOND::equals));
		assertTrue(restored.canOpenDoor(SECOND, FIRST::equals));
		assertFalse(restored.canOpenDoor(SECOND, partner -> false));
		restored.releaseDoor(SECOND);
		assertTrue(restored.canOpenDoor(FIRST, partner -> false));
	}

	@Test
	public void damageCapsAtEachDoorLimitAndAlarmOwnershipIsExclusive() {
		var ledger = new FacilitySavedData();
		var unit = registerUnit(ledger, pos(0));
		var neighbor = registerUnit(ledger, pos(4));
		ledger.claimDoor(unit, FIRST);
		assertTrue(ledger.bindAlarm(unit, ALARM));
		assertFalse(ledger.bindAlarm(neighbor, ALARM));
		assertEquals(Set.of(ALARM), ledger.alarms(unit));
		for (int maximum : new int[]{100, 150, 250, 500}) {
			assertFalse(ledger.damageDoor(FIRST, maximum, maximum - 1));
			assertTrue(ledger.damageDoor(FIRST, maximum, Integer.MAX_VALUE));
			assertTrue(ledger.isDoorBroken(FIRST, maximum));
			assertTrue(ledger.resetDoorDurability(FIRST));
			assertFalse(ledger.isDoorBroken(FIRST, maximum));
		}
		ledger.unregisterUnit(unit);
		assertTrue(ledger.doorsToReset().contains(ALARM));
		assertTrue(ledger.bindAlarm(neighbor, ALARM));
		assertFalse(ledger.doorsToReset().contains(ALARM));
	}

	private static UUID registerUnit(FacilitySavedData ledger, GlobalPos position) {
		var facility = UUID.randomUUID();
		var unit = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.registerUnit(unit, facility, position);
		return unit;
	}

	private static GlobalPos pos(int x) {
		return GlobalPos.of(Level.OVERWORLD, new BlockPos(x, 64, 0));
	}
}
