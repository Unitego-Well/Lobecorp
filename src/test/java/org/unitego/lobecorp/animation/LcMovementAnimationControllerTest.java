package org.unitego.lobecorp.animation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LcMovementAnimationControllerTest {

	@Test
	public void stopDoesNotWaitForSmoothedPlaybackSpeed() {
		var movement = new LcMovementAnimationController();
		movement.updateSmoothed(0.15, 1);
		movement.updateSmoothed(0, 2);

		assertFalse(movement.moving());
		assertTrue(movement.speed() > 0);
	}

	@Test
	public void slowingToNormalWalkDoesNotExitMovement() {
		var movement = new LcMovementAnimationController();
		movement.updateSmoothed(0.2, 1);
		movement.updateSmoothed(0.04, 2);

		assertTrue(movement.moving());
	}

	@Test
	public void sharpBrakingStartsExitWithoutReenteringOnResidualMotion() {
		var movement = new LcMovementAnimationController();
		movement.updateSmoothed(0.08, 1);
		movement.updateSmoothed(0.016, 2);
		assertFalse(movement.moving());

		movement.updateSmoothed(0.012, 3);
		assertFalse(movement.moving());

		movement.updateSmoothed(0.06, 4);
		assertTrue(movement.moving());
	}

	@Test
	public void stableSlowMovementCanRecoverAfterBraking() {
		var movement = new LcMovementAnimationController();
		movement.updateSmoothed(0.08, 1);
		movement.updateSmoothed(0.015, 2);
		movement.updateSmoothed(0.015, 3);
		assertFalse(movement.moving());

		movement.updateSmoothed(0.015, 4);
		assertTrue(movement.moving());
	}

	@Test
	public void repeatedSampleInSameTickDoesNotChangeStateOrSpeed() {
		var movement = new LcMovementAnimationController();
		movement.updateSmoothed(0.1, 1);
		double speed = movement.speed();
		movement.updateSmoothed(0, 1);

		assertTrue(movement.moving());
		assertEquals(speed, movement.speed());
	}
}
