package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.entity.employee.EmployeeAi;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.entity.employee.EmployeeAi.Gate;
import org.unitego.lobecorp.world.entity.employee.EmployeeAi.Route;

import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class EmployeeAirlockTest {
	@Test
	void nearestUnboundDoorCannotDisplaceAFartherDoorOwnedByTheTaskUnit() {
		var level = mock(ServerLevel.class);
		var employee = mock(FacilityEmployee.class, withSettings().mockMaker(MockMakers.INLINE)
				.defaultAnswer(call -> call.getMethod().getName().equals("distanceToSqr")
						? Vec3.ZERO.distanceToSqr(call.getArgument(0)) : RETURNS_DEFAULTS.answer(call)));
		var near = BlockPos.ZERO;
		var far = new BlockPos(10, 0, 0);
		var door = LcBlocks.AIRTIGHT_DOOR.get().defaultBlockState().setValue(AirtightDoorBlock.FACING, Direction.SOUTH);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.isLoaded(near)).thenReturn(true);
		when(level.isLoaded(far)).thenReturn(true);
		when(level.getBlockState(near)).thenReturn(door);
		when(level.getBlockState(far)).thenReturn(door);
		var ledger = new FacilitySavedData();
		var facility = UUID.randomUUID();
		var unit = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.registerUnit(unit, facility, GlobalPos.of(Level.OVERWORLD, far.south()));
		ledger.claimDoor(unit, GlobalPos.of(Level.OVERWORLD, far));
		var room = new ContainmentRoomSnapshot(ContainmentRoomStatus.SEALED_STABLE, Optional.empty(), 2, 1,
				Set.of(near, far), Set.of(near.south(), far.south()), Set.of(), 0);
		var route = EmployeeAi.plan(level, ledger, unit, far.south(), room, employee).orElseThrow();
		assertFalse(route.permits(near, 0, false));
		assertTrue(route.permits(far, 0, false));
	}

	@Test
	void routeAuthorizesOnlyOneDoorAtATimeInEachDirection() {
		var route = route();
		var outer = new BlockPos(0, 0, 0);
		var inner = new BlockPos(0, 0, 3);
		assertTrue(route.permits(outer, 0, false));
		assertFalse(route.permits(inner, 0, false));
		assertTrue(route.permits(inner, 1, false));
		assertFalse(route.permits(outer, 1, false));
		assertTrue(route.permits(inner, 2, true));
		assertFalse(route.permits(outer, 2, true));
		assertTrue(route.permits(outer, 1, true));
		assertFalse(route.permits(inner, 1, true));
		assertFalse(route.permits(outer, 0, true));
		assertFalse(route.permits(new BlockPos(12, 0, 12), 1, true));
		assertEquals(inner, route.partner(outer));
	}

	@Test
	void savedRouteCanRetreatFromTheBufferAndDoorwayWithoutALiveSession() {
		var route = route();
		var saved = Route.CODEC.encodeStart(JsonOps.INSTANCE, route).getOrThrow();
		var restored = Route.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertEquals(route.unit(), restored.unit());
		var outer = new BlockPos(0, 0, 0);
		var inner = new BlockPos(0, 0, 3);
		int buffer = restored.exitIndex(new Vec3(0.5, 0, 1.5), 1);
		assertTrue(restored.permits(outer, buffer, true));
		int threshold = restored.exitIndex(new Vec3(0.5, 0, 3.3), 1);
		assertTrue(restored.permits(inner, threshold, true));
		assertFalse(restored.permits(outer, threshold, true));
	}

	private static Route route() {
		var outer = BlockPos.ZERO;
		var inner = new BlockPos(0, 0, 3);
		return new Route(UUID.randomUUID(), GlobalPos.of(Level.OVERWORLD, new BlockPos(0, 0, 5)), List.of(
				new Gate(outer, outer.north(), outer.south()),
				new Gate(inner, inner.north(), inner.south())));
	}
}
