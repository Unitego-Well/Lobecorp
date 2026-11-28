package org.unitego.lobecorp.client.particle.text;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GlyphBillboardTest {
	@Test void downwardLineKeepsAnchorAndFacesEachLetterAtViewer() {
		var baseline = GlyphBillboard.baseline(0, 2, -4, (float) Math.toRadians(-35), 1, 0);
		var start = GlyphBillboard.face(baseline, -1, 0, 1, 0);
		var end = GlyphBillboard.face(baseline, 1, 0, 1, 0);
		assertTrue(start.m31() > end.m31());
		assertTrue(start.m30() < end.m30());
		assertEquals(2, (start.m31() + end.m31()) / 2, 0.0001);
		for (var pose : java.util.List.of(start, end)) {
			var towardViewer = pose.getTranslation(new Vector3f()).negate().normalize();
			var normal = pose.transformDirection(0, 0, 1, new Vector3f()).normalize();
			assertEquals(1, normal.dot(towardViewer), 0.0001);
		}
	}
	@Test void fadeUsesTimeSinceRevealAndDoesNotLoop() {
		assertEquals(0, GlyphBillboard.opacity(0, 5));
		assertEquals(0.5F, GlyphBillboard.opacity(2.5, 5));
		assertEquals(1, GlyphBillboard.opacity(100, 5));
		assertEquals(1, GlyphBillboard.opacity(0, 0));
	}
}
