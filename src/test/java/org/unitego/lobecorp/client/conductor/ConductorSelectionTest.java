package org.unitego.lobecorp.client.conductor;

import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.conductor.data.ConductorDirectory;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConductorSelectionTest {
	private final ConductorSelection selection = new ConductorSelection();
	private final UUID first = UUID.randomUUID();
	private final UUID second = UUID.randomUUID();
	private final UUID target = UUID.randomUUID();

	@Test
	void reusesImmutableSnapshotUntilMembershipChanges() {
		selection.add(first);
		selection.add(second);
		var original = selection.ordered();
		selection.add(first);
		selection.remove(target);
		assertSame(original, selection.ordered());
		assertThrows(UnsupportedOperationException.class, original::clear);

		selection.remove(first);
		selection.add(first);
		assertEquals(List.of(second, first), selection.ordered());
		assertEquals(List.of(first, second), original);
	}

	@Test
	void repeatedRenderQueriesReadEachSelectedUnitOncePerDirectory() {
		var directory = mock(ConductorDirectory.class, withSettings().mockMaker(MockMakers.INLINE));
		when(directory.unit(first)).thenReturn(unit("blue", ConductorData.OrderType.MOVE, target));
		when(directory.unit(second)).thenReturn(unit("red", ConductorData.OrderType.ATTACK, target));
		selection.add(first);
		selection.add(second);

		for (int entity = 0; entity < 128; entity++) {
			var candidate = new UUID(0, entity);
			assertFalse(selection.isTargeted(candidate, directory));
			assertFalse(selection.isAttackTarget(candidate, directory));
		}

		assertTrue(selection.isAttackTarget(target, directory));
		verify(directory).unit(first);
		verify(directory).unit(second);
		verifyNoMoreInteractions(directory);
	}

	@Test
	void distinguishesOutlineTargetsFromAttackRingsAcrossSelectionChanges() {
		var directory = directory(target);
		selection.add(first);
		assertTrue(selection.isTargeted(target, directory));
		assertFalse(selection.isAttackTarget(target, directory));

		selection.add(second);
		assertTrue(selection.isAttackTarget(target, directory));
		selection.remove(second);
		assertFalse(selection.isAttackTarget(target, directory));
		assertTrue(selection.isTargeted(target, directory));
		selection.clear();
		assertFalse(selection.isTargeted(target, directory));
		assertTrue(selection.ordered().isEmpty());
	}

	@Test
	void refreshesTargetsOnDirectoryReplacementWithoutChangingSelection() {
		selection.add(second);
		var original = selection.ordered();
		assertTrue(selection.isAttackTarget(target, directory(target)));
		var updated = directory(first);
		assertFalse(selection.isTargeted(target, updated));
		assertTrue(selection.isAttackTarget(first, updated));
		assertFalse(selection.isTargeted(first, ConductorDirectory.empty()));
		assertSame(original, selection.ordered());
	}

	@Test
	void boxSelectionOnlyFiltersWhenPreferredTeamIsPresent() {
		var directory = directory(target);
		selection.add(first);
		selection.add(target);
		selection.add(second);
		assertTrue(selection.isAttackTarget(target, directory));
		selection.preferTeam("missing", directory);
		assertEquals(List.of(first, target, second), selection.ordered());
		selection.preferTeam("blue", directory);
		assertEquals(List.of(first), selection.ordered());
		assertFalse(selection.contains(second));
		assertFalse(selection.isAttackTarget(target, directory));
	}

	private ConductorDirectory directory(UUID destination) {
		return new ConductorDirectory(Map.of(), Map.of(
				first.toString(), unit("blue", ConductorData.OrderType.MOVE, destination),
				second.toString(), unit("red", ConductorData.OrderType.ATTACK, destination)), Map.of());
	}

	private static ConductorData.Unit unit(String team, ConductorData.OrderType order, UUID destination) {
		return new ConductorData.Unit("minecraft:overworld", team, ConductorData.BehaviorState.IDLE, order,
				destination.toString(), 0, 0, 0, 0, 0, ConductorData.AttackState.AUTO, "", null,
				ConductorData.MoveResult.NONE, 1, ConductorData.CombatBehavior.NEUTRAL);
	}
}
