package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.item.component.FacilityLinkerData;

import java.util.Set;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class FacilityDoorTest {
	private static final GlobalPos FIRST = pos(1);
	private static final GlobalPos SECOND = pos(2);
	private static final GlobalPos ALARM = pos(3);

	@Test
	void restoredPowerOnlyCancelsTheStalePowerLossClose() {
		var world = mock(ServerLevel.class);
		var door = LcBlocks.AIRTIGHT_DOOR.get();
		var position = BlockPos.ZERO;
		var powered = door.defaultBlockState().setValue(AirtightDoorBlock.OPEN, true).setValue(AirtightDoorBlock.POWERED, true);
		var unpowered = powered.setValue(AirtightDoorBlock.POWERED, false);
		when(world.getRandom()).thenReturn(RandomSource.create(0));
		when(world.isLoaded(position)).thenReturn(true);
		when(world.getBlockState(position)).thenReturn(powered, unpowered);
		when(world.getEntitiesOfClass(eq(Player.class), any(AABB.class), any())).thenReturn(List.of(mock(Player.class)));

		powered.handleNeighborChanged(world, position, Blocks.STONE, null, false);
		verify(world).scheduleTick(position, door, 20);
		when(world.getBlockState(position)).thenReturn(unpowered);
		when(world.hasNeighborSignal(position)).thenReturn(true);
		unpowered.handleNeighborChanged(world, position, Blocks.STONE, null, false);
		verify(world).setBlock(position, powered, Block.UPDATE_CLIENTS);

		when(world.getEntitiesOfClass(eq(Player.class), any(AABB.class), any())).thenReturn(List.of());
		clearInvocations(world);
		powered.tick(world, position, RandomSource.create(0));
		verify(world, never()).setBlock(eq(position), any(), eq(Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE));

		var locked = powered.setValue(AirtightDoorBlock.LOCKED, true);
		when(world.getBlockState(position)).thenReturn(locked);
		locked.tick(world, position, RandomSource.create(0));
		verify(world).setBlock(position, locked.setValue(AirtightDoorBlock.OPEN, false), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);

		var passage = powered.setValue(AirtightDoorBlock.PASSAGE_CLOSE_PENDING, true);
		when(world.getBlockState(position)).thenReturn(passage);
		passage.tick(world, position, RandomSource.create(0));
		verify(world).setBlock(position, powered.setValue(AirtightDoorBlock.OPEN, false), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
	}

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
