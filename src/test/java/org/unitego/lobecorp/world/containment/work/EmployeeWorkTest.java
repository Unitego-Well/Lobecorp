package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomSnapshot;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomStatus;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class EmployeeWorkTest {
	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void workKeepsAllPositiveBoxesForSpecimensWithoutCounters(boolean physical) {
		var level = mock(ServerLevel.class);
		var worker = mock(ServerPlayer.class);
		var profile = mock(WorkerProfile.class);
		var workerId = UUID.randomUUID();
		when(profile.workerEntity()).thenReturn(worker);
		when(worker.getUUID()).thenReturn(workerId);
		when(worker.level()).thenReturn(level);

		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("no_counter_work_test"));
		var definition = new AbnormalityDefinition(physical ? Optional.of(() -> EntityType.ZOMBIE) : Optional.empty(),
				DangerLevel.ZAYIN, new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 4, 0,
				Map.of(), List.of(), false);
		var data = new FacilitySavedData(ignored -> definition) {};
		var core = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
		var facility = UUID.randomUUID();
		var unit = UUID.randomUUID();
		var specimenId = UUID.randomUUID();
		data.createFacility(facility, workerId);
		data.registerUnit(unit, facility, core);
		data.beginShift(facility, 10, 0, 20);
		var specimen = new SpecimenData(key, SpecimenState.CONTAINED, 0, 1, Optional.of(core),
				Optional.empty(), Optional.empty(), 0, 0, 0, 0).withUnitId(unit);
		data.addSpecimen(facility, specimenId, specimen);

		var room = new ContainmentRoomSnapshot(ContainmentRoomStatus.SEALED_STABLE, Optional.empty(), 1, 1,
				Set.of(), Set.of(BlockPos.ZERO), Set.of(), 0);
		var session = spy(new WorkSession(profile, workerId, unit, facility, specimenId, core, WorkType.INSTINCT,
				data.specimen(facility, specimenId).orElseThrow(), definition, room));
		doReturn(3).when(session).positive();

		assertTrue(WorkSessions.settle(mock(MinecraftServer.class), data, session, worker, 1, false));
		assertEquals(3, data.facility(facility).orElseThrow().pendingShiftEnergy());
		var settled = data.specimen(facility, specimenId).orElseThrow();
		assertEquals(0, settled.qliphoth());
		assertEquals(SpecimenState.CONTAINED, settled.state());
	}

	@Test
	void employeeCanReserveAndRemainQueuedBeyondPlayerRange() {
		var door = new BlockPos(8, 0, 8);
		var player = mock(ServerPlayer.class);
		var employee = mock(FacilityEmployee.class, withSettings().mockMaker(MockMakers.INLINE));
		when(player.distanceToSqr(door.getCenter())).thenReturn(49D, 36D);
		assertFalse(WorkSessions.allowedQueueRange(player, Set.of(door)));
		assertTrue(WorkSessions.allowedQueueRange(player, Set.of(door)));
		assertTrue(WorkSessions.allowedQueueRange(employee, Set.of(door)));
	}

	@Test
	void failedOpportunityConsumesTheWindowBeforeRollingAgain() {
		var level = mock(ServerLevel.class);
		var worker = UUID.randomUUID();
		var employee = mock(FacilityEmployee.class, withSettings().mockMaker(MockMakers.INLINE)
				.defaultAnswer(call -> switch (call.getMethod().getName()) {
					case "workerEntity" -> call.getMock();
					case "level" -> level;
					case "getUUID" -> worker;
					default -> RETURNS_DEFAULTS.answer(call);
				}));
		var supervisor = UUID.randomUUID();
		var core = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("employee_test"));
		var definition = new AbnormalityDefinition(Optional.empty(), DangerLevel.ZAYIN,
				new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 4, 2, Map.of(), List.of(), false);
		var specimen = new SpecimenData(key, SpecimenState.CONTAINED, 2, 1,
				Optional.of(core), Optional.empty(), Optional.empty(), 0, 0, 0, 3);
		var room = new ContainmentRoomSnapshot(ContainmentRoomStatus.SEALED_STABLE, Optional.empty(), 1, 1,
				Set.of(), Set.of(BlockPos.ZERO), Set.of(), 0);
		var session = new WorkSession(employee, supervisor, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
				core, WorkType.INSTINCT, specimen, definition, room);
		var rolls = new AtomicInteger();
		assertFalse(session.tryEmployeeOpportunity(0, () -> {
			rolls.incrementAndGet();
			return false;
		}));
		assertFalse(session.tryEmployeeOpportunity(0, () -> {
			rolls.incrementAndGet();
			return true;
		}));
		assertTrue(session.tryEmployeeOpportunity(1, () -> {
			rolls.incrementAndGet();
			return true;
		}));
		assertEquals(2, rolls.get());
		assertEquals(worker, session.worker);
		assertEquals(supervisor, session.supervisor);
	}
}
