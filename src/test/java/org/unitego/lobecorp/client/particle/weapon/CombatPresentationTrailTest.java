package org.unitego.lobecorp.client.particle.weapon;

import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatPresentationTrailTest {
	@Test
	void unseenShotGetsOneTerminalTrailAndClosesBeforeLateMirrorTick() {
		var trails = new HashMap<Long, CombatPresentation.ShotTrailState>();
		long shotId = (long) Integer.MAX_VALUE + 1;

		assertTrue(CombatPresentation.needsTerminalShot(trails, shotId, 10));
		assertTrue(trails.get(shotId).terminal());
		assertFalse(CombatPresentation.needsTerminalShot(trails, shotId, 11));
	}

	@Test
	void shotAlreadyPresentedByMirrorDoesNotGetAnotherTrail() {
		var trails = new HashMap<Long, CombatPresentation.ShotTrailState>();
		trails.put(7L, new CombatPresentation.ShotTrailState(40, false));

		assertFalse(CombatPresentation.needsTerminalShot(trails, 7L, 10));
		assertTrue(trails.get(7L).terminal());
	}
}
