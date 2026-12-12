package org.unitego.lobecorp.network.tc.weapon;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatPresentationRangeTest {
	@Test
	void leapAudioDoesNotExtendParticleRadiusAndSilentLandingDoesNotExtendAudience() {
		assertEquals(48.0, CombatPresentationPayload.receptionRange(Kind.SWEEPER_TAKEOFF, true));
		assertEquals(64.0, CombatPresentationPayload.receptionRange(Kind.SWEEPER_LAND, true));
		assertEquals(32.0, CombatPresentationPayload.receptionRange(Kind.SWEEPER_LAND, false));
		assertTrue(CombatPresentationPayload.withinParticleRange(Vec3.ZERO, new Vec3(32, 0, 0)));
		assertFalse(CombatPresentationPayload.withinParticleRange(Vec3.ZERO, new Vec3(33, 0, 0)));
	}

	@Test
	void sonicAudienceCanReachAnOriginalSampleOutsideOriginRange() {
		var extent = new Vec3(20, 0, 0);
		var observer = new Vec3(56, 0, 0);
		var lastSample = extent.normalize().scale(CombatPresentationPayload.sonicSteps(extent) - 1);

		assertFalse(CombatPresentationPayload.withinParticleRange(observer, Vec3.ZERO));
		assertTrue(CombatPresentationPayload.withinParticleRange(observer, lastSample));
	}
}
