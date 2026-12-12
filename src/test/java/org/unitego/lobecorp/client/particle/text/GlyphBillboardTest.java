package org.unitego.lobecorp.client.particle.text;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.particle.text.TextGlyphAnimation;
import org.unitego.lobecorp.particle.text.TextParticleSnapshot;
import org.unitego.lobecorp.particle.text.TextRevealMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class GlyphBillboardTest {
	@Test void baselineAlignmentIsOptInOnTheWire() {
		var snapshot = new TextParticleSnapshot(UUID.randomUUID(), 1, 2, Component.literal("憎恶"), Vec3.ZERO,
				new Vec3(0, 0, 182), 1, TextRevealMode.DIRECT, 1, TextGlyphAnimation.NONE, Map.of(), 0, true, 5, true);
		var codec = TextParticleSnapshot.CODEC;
		var encoded = codec.encodeStart(JsonOps.INSTANCE, snapshot).getOrThrow().getAsJsonObject();
		assertEquals(snapshot, codec.parse(JsonOps.INSTANCE, encoded).getOrThrow());
		encoded.remove("upright_along_baseline");
		assertFalse(codec.parse(JsonOps.INSTANCE, encoded).getOrThrow().uprightAlongBaseline());
	}
	@Test void fullCircleChangesPositionsButNeverInvertsTheFace() {
		for (int degrees = 0; degrees < 360; degrees++) {
			var line = GlyphBillboard.baseline(0, 0, -8, 0, 0, (float) Math.toRadians(degrees), 1);
			var direction = line.getColumn(0, new Vector3f());
			for (int cameraSide : new int[]{1, -1}) {
				float depth = -8F * cameraSide;
				line.m32(depth);
				var face = GlyphBillboard.face(line, 1, 0, 1, 0);
				var center = face.getTranslation(new Vector3f());
				var cameraRight = new Vector3f(cameraSide, 0, 0);
				GlyphBillboard.alignUpright(face, line, cameraRight, 0, Float.NaN);
				assertEquals(0, face.getTranslation(new Vector3f()).distance(center), 0.00001);
				var top = face.transformDirection(0, -1, 0, new Vector3f());
				float projectedUp = top.y - center.y / depth * top.z;
				assertTrue(projectedUp > -0.00001, "基线=" + degrees + " 相机侧=" + cameraSide + " 屏幕向上分量=" + projectedUp + " 顶向=" + top + " 字心=" + center);
				var horizontal = face.getColumn(0, new Vector3f());
				assertEquals(0, new Vector3f(direction).cross(horizontal).dot(center.normalize()), 0.04);
			}
		}
	}

	@Test void verticalJitterRetainsBranchAndAnimatedTextStaysReadable() {
		float previous = Float.NaN;
		for (float slope : new float[]{87, 89.8F, 90.2F, 89.9F, 91.5F, 94}) {
			var line = GlyphBillboard.baseline(0, 0, -8, 0, 0, (float) Math.toRadians(slope), 1);
			var face = GlyphBillboard.face(line, 0, 0, 1, 0);
			float wobble = (float) Math.toRadians(-7.5);
			previous = GlyphBillboard.alignUpright(face, line, new Vector3f(1, 0, 0), wobble, previous);
			assertEquals(slope < 93, previous > 0);
			face.rotateZ(wobble);
			assertTrue(face.transformDirection(0, -1, 0, new Vector3f()).y >= -0.00001);
		}
	}
	@Test void downwardLineKeepsAnchorAndFacesEachLetterAtViewer() {
		var baseline = GlyphBillboard.baseline(0, 2, -4, 0, 0, (float) Math.toRadians(-35), 1);
		var start = GlyphBillboard.face(baseline, -1, 0, 1, 0);
		var end = GlyphBillboard.face(baseline, 1, 0, 1, 0);
		assertTrue(start.m31() > end.m31());
		assertTrue(start.m30() < end.m30());
		assertEquals(2, (start.m31() + end.m31()) / 2, 0.0001);
		for (var pose : List.of(start, end)) {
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
