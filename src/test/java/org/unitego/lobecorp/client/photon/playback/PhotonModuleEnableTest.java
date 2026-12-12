package org.unitego.lobecorp.client.photon.playback;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PhotonModuleEnableTest {
	@Test
	void nestedPropertiesUseTopLevelModuleUnlessExplicitlyControlled() {
		var explicit = Set.of("config.noise.enable");
		assertNull(PhotonNamedPlan.moduleEnablePath("config.noise.strength", explicit));
		assertEquals("config.noise.enable", PhotonNamedPlan.moduleEnablePath("config.noise.strength", Set.of()));
		assertEquals("config.shape.enable", PhotonNamedPlan.moduleEnablePath("config.shape.box.size", explicit));
	}

	@Test
	void enableTracksAndNonModulePropertiesNeverEnableAnotherTrack() {
		assertNull(PhotonNamedPlan.moduleEnablePath("config.shape.enable", Set.of()));
		assertNull(PhotonNamedPlan.moduleEnablePath("config.startRotation", Set.of()));
		assertNull(PhotonNamedPlan.moduleEnablePath("transform.position.x", Set.of()));
	}
}
