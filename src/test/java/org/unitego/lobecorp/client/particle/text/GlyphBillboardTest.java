package org.unitego.lobecorp.client.particle.text;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GlyphBillboardTest {
	@Test void downwardLineKeepsAnchorAndFacesEachLetterAtViewer() {
		var baseline = GlyphBillboard.baseline(0, 2, -4, 0, 0, (float) Math.toRadians(-35), 1);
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
	@Test void orbitChangesIndividualFacesButNotTheThreeWorldCenters() {
		var anchor = new Vector3f(10, 3, -4);
		var cameras = new Vector3f[]{new Vector3f(10, 2, 4), new Vector3f(3, 6, -8)};
		var reference = new Vector3f[3];
		for (var camera : cameras) {
			var relative = new Vector3f(anchor).sub(camera);
			var line = GlyphBillboard.baseline(relative.x, relative.y, relative.z, 0, 0.45F, -0.6F, 1);
			for (int index = 0; index < 3; index++) {
				var pose = GlyphBillboard.face(line, index - 1, 0, 1, 0);
				var center = pose.getTranslation(new Vector3f()).add(camera);
				if (reference[index] == null) reference[index] = center;
				else assertEquals(0F, reference[index].distance(center), 0.00001F);
				var facing = pose.transformDirection(0, 0, 1, new Vector3f()).normalize();
				assertEquals(1F, facing.dot(new Vector3f(camera).sub(center).normalize()), 0.00001F);
				if (index == 1) {
					pose.rotateZ(1.2F);
					assertEquals(0F, center.distance(pose.getTranslation(new Vector3f()).add(camera)), 0.00001F);
				}
			}
		}
	}
	@Test void fadeUsesTimeSinceRevealAndDoesNotLoop() {
		assertEquals(0, GlyphBillboard.opacity(0, 5));
		assertEquals(0.5F, GlyphBillboard.opacity(2.5, 5));
		assertEquals(1, GlyphBillboard.opacity(100, 5));
		assertEquals(1, GlyphBillboard.opacity(0, 0));
	}
}
