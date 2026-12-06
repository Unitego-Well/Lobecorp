package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot.Grade;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot.Phase;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class WorkSnapshotTest {
	@Test
	public void onlySettledAttemptsHaveGrades() {
		assertEquals(Optional.empty(), snapshot(Phase.ACTIVE, 2, 0).grade());
		assertEquals(Optional.empty(), snapshot(Phase.DIED, 2, 0).grade());
		assertEquals(Optional.empty(), snapshot(Phase.LEFT, 0, 0).grade());
	}

	@Test
	public void earlyDepartureGradesTheBoxesAlreadyProcessed() {
		assertEquals(Optional.of(Grade.GOOD), snapshot(Phase.LEFT, 3, 1).grade());
		assertEquals(Optional.of(Grade.NORMAL), snapshot(Phase.LEFT, 2, 2).grade());
		assertEquals(Optional.of(Grade.BAD), snapshot(Phase.LEFT, 1, 3).grade());
	}

	@Test
	public void hudPredictsElapsedTimeFromTheLatestUnpausedConfirmation() {
		var active = hudSnapshot(40, 100, false, BlockPos.ZERO);
		assertEquals(40L, active.displayElapsedTicks(0));
		assertEquals(48L, active.displayElapsedTicks(8));
		assertEquals(100L, active.displayElapsedTicks(99));
		assertEquals(40L, hudSnapshot(40, 100, true, BlockPos.ZERO).displayElapsedTicks(8));
		assertEquals(62L, hudSnapshot(62, 150, false, BlockPos.ZERO).displayElapsedTicks(0));
	}

	@Test
	public void hudUpdatesIgnoreElapsedOnlyAndObserveChangesSinceLastConfirmation() {
		var confirmed = hudSnapshot(40, 100, false, BlockPos.ZERO);
		assertTrue(confirmed.sameHudState(hudSnapshot(45, 100, false, BlockPos.ZERO)));
		assertFalse(confirmed.sameHudState(hudSnapshot(60, 150, false, BlockPos.ZERO)));
		assertFalse(confirmed.sameHudState(hudSnapshot(45, 100, false, BlockPos.ZERO.above())));
		assertFalse(confirmed.sameHudState(hudSnapshot(40, 100, true, BlockPos.ZERO)));
	}

	@Test
	public void openDoorSuspendsBoxesAndOpportunityUntilTheNextValidTick() {
		var clock = new WorkClock(200);
		advance(clock, 49, true);
		assertEquals(1, clock.boxesDue(8));
		assertTrue(clock.inWindow(0, 3, 20, 20));
		assertFalse(clock.inWindow(0, 3, 0, 6));

		advance(clock, 100, false);
		assertTrue(clock.paused());
		assertEquals(49, clock.elapsed());
		assertEquals(1, clock.boxesDue(8));
		assertFalse(clock.inWindow(0, 3, 20, 20));

		clock.advance(true);
		assertFalse(clock.paused());
		assertEquals(50, clock.elapsed());
		assertEquals(2, clock.boxesDue(8));
		assertTrue(clock.inWindow(0, 3, 0, 6));
	}

	@Test
	public void exitDuringPauseSettlesOnlyEarnedBoxes() {
		var clock = new WorkClock(200);
		advance(clock, 75, true);
		advance(clock, 75, false);

		int earned = clock.boxesDue(8);
		var exit = new WorkSnapshot(UUID.randomUUID(), UUID.randomUUID(), WorkType.INSTINCT, Phase.LEFT,
				earned - 1, 1, 8, -1, Optional.empty(), clock.elapsed(), clock.duration(), false);
		assertEquals(3, exit.positiveBoxes() + exit.negativeBoxes());
		assertEquals(75, exit.elapsedTicks());
		assertEquals(Optional.of(Grade.NORMAL), exit.grade());
	}

	@Test
	public void invalidRequestsDoNotResolveTargetsOrChangeInteractionState() {
		var clock = new WorkClock(200);
		advance(clock, 100, true);
		var applied = new AtomicInteger();

		assertFalse(clock.tryInteract(0, 1, 3, () -> applied.incrementAndGet() > 0));
		assertFalse(clock.tryInteract(-1, -1, 3, () -> applied.incrementAndGet() > 0));
		assertFalse(clock.tryInteract(3, 1, 3, () -> applied.incrementAndGet() > 0));
		assertFalse(clock.tryInteract(Integer.MAX_VALUE, 1, 3, () -> applied.incrementAndGet() > 0));
		assertEquals(0, applied.get());
		assertEquals(100, clock.elapsed());
		assertEquals(4, clock.boxesDue(8));
		assertTrue(clock.tryInteract(1, 1, 3, () -> applied.incrementAndGet() > 0));
		assertEquals(1, applied.get());
	}

	private static void advance(WorkClock clock, int ticks, boolean valid) {
		for (int tick = 0; tick < ticks; tick++) {
			clock.advance(valid);
		}
	}

	private static WorkSnapshot snapshot(Phase phase, int positive, int negative) {
		return new WorkSnapshot(UUID.randomUUID(), UUID.randomUUID(), WorkType.INSTINCT, phase,
				positive, negative, 8, -1, Optional.empty(), 0, 0, false);
	}

	private static WorkSnapshot hudSnapshot(int elapsed, int duration, boolean paused, BlockPos target) {
		return new WorkSnapshot(UUID.randomUUID(), UUID.randomUUID(), WorkType.INSIGHT, Phase.ACTIVE,
				1, 0, 8, 0, Optional.of(target), elapsed, duration, paused);
	}
}
