package org.unitego.lobecorp.client.photon.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueenBeamMeshTest {
	@Test
	void modesSelectLayerCount() {
		assertEquals(0, QueenBeamMesh.Mode.EMPTY.layers);
		assertEquals(0, QueenBeamMesh.Mode.LEGACY_2D.layers);
		assertEquals(1, QueenBeamMesh.Mode.MESH_SINGLE.layers);
		assertEquals(2, QueenBeamMesh.Mode.MESH_DUAL.layers);
	}

	@Test
	void phaseProgressDrivesOpacity() {
		assertEquals(0.578125f, QueenBeamMesh.opacity(0.25f, false), 1e-6f);
		assertEquals(0.5625f, QueenBeamMesh.opacity(0.25f, true), 1e-6f);
		assertEquals(0f, QueenBeamMesh.opacity(1f, true));
		assertEquals(1f, QueenBeamMesh.opacity(1f, false));
	}
}
