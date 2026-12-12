package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TheQueenOfHatredReentryTest {
	@Test
	public void innerBypassDoesNotInheritOrEraseOuterInterception() {
		var scope = new TheQueenOfHatred.PhaseDamageScope();
		boolean outer = scope.enter(true);
		assertTrue(scope.interceptLethal(0));
		boolean inner = scope.enter(false);
		assertFalse(scope.interceptLethal(0));
		assertFalse(scope.exit(inner));
		assertTrue(scope.interceptLethal(0));
		assertTrue(scope.exit(outer));
	}

	@Test
	public void innerLethalHitDefersAdvanceUntilOuterExit() {
		var scope = new TheQueenOfHatred.PhaseDamageScope();
		boolean outer = scope.enter(false);
		boolean inner = scope.enter(true);
		assertTrue(scope.interceptLethal(0));
		assertFalse(scope.exit(inner));
		assertFalse(scope.interceptLethal(0));
		assertTrue(scope.exit(outer));
	}

	@Test
	public void repeatedLethalHitsAdvanceOnce() {
		var scope = new TheQueenOfHatred.PhaseDamageScope();
		boolean outer = scope.enter(true);
		assertTrue(scope.interceptLethal(0));
		assertTrue(scope.interceptLethal(-1));
		assertTrue(scope.exit(outer));
		assertFalse(scope.exit(scope.enter(true)));
	}

	@Test
	public void nonLethalExitClearsInterception() {
		var scope = new TheQueenOfHatred.PhaseDamageScope();
		boolean outer = scope.enter(true);
		assertFalse(scope.interceptLethal(1));
		assertFalse(scope.exit(outer));
		assertFalse(scope.interceptLethal(0));
	}

	@Test
	public void exceptionalExitRestoresOuterInterceptionAndClearsPendingAdvance() {
		var scope = new TheQueenOfHatred.PhaseDamageScope();
		assertThrows(IllegalStateException.class, () -> {
			boolean outer = scope.enter(true);
			try {
				boolean inner = scope.enter(false);
				try {
					throw new IllegalStateException();
				} finally {
					assertFalse(scope.exit(inner));
					assertTrue(scope.interceptLethal(0));
				}
			} finally {
				assertTrue(scope.exit(outer));
			}
		});
		assertFalse(scope.interceptLethal(0));
		assertFalse(scope.exit(scope.enter(false)));
	}
}
