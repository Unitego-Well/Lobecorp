package org.unitego.lobecorp.world.entity.damage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SoulTypeTest {
	@Test
	public void penaltyTracksCurrentSoulAndPartialRecovery() {
		var type = new SoulType(0.1, -1);
		assertEquals(0, type.healthPenaltyRatio(20, 20), 1e-9);
		assertEquals(0.05, type.healthPenaltyRatio(10, 20), 1e-9);
		assertEquals(0.025, type.healthPenaltyRatio(15, 20), 1e-9);
		assertEquals(0.1, type.healthPenaltyRatio(0, 20), 1e-9);
		assertEquals(0, type.healthPenaltyRatio(20, 20), 1e-9);
	}

	@Test
	public void penaltyUsesAssignedCoefficientAndCurrentMaximum() {
		var type = new SoulType(0.5, 0);
		assertEquals(0.25, type.healthPenaltyRatio(10, 20), 1e-9);
		assertEquals(0.25, type.healthPenaltyRatio(20, 40), 1e-9);
		assertEquals(0.5, type.healthPenaltyRatio(0, 20), 1e-9);
		assertEquals(0, type.healthPenaltyRatio(0, 0), 1e-9);
	}

	@Test
	public void overflowUsesSoulCapacityAndEffectiveHealth() {
		assertEquals(12.5F, LcDamageContext.convertSoulOverflow(5, 20, 50));
		assertEquals(25.0F, LcDamageContext.convertSoulOverflow(5, 20, 100));
		assertEquals(20.0F, LcDamageContext.convertSoulOverflow(8, 20, 50));
		assertEquals(0, LcDamageContext.convertSoulOverflow(0, 20, 50));
		assertEquals(0, LcDamageContext.convertSoulOverflow(8, 0, 50));
	}
}
