package org.unitego.lobecorp.world.hitbox.geometry;

import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.unitego.seedoflight.api.hitbox.BoxRingCylinderSize;
import org.unitego.seedoflight.api.hitbox.BoxSize;
import org.unitego.seedoflight.api.hitbox.ConeSize;
import org.unitego.seedoflight.api.hitbox.CylinderSize;
import org.unitego.seedoflight.api.hitbox.EllipsoidSize;
import org.unitego.seedoflight.api.hitbox.HitboxGeometry;
import org.unitego.seedoflight.api.hitbox.HitboxGeometry.Pose;
import org.unitego.seedoflight.api.hitbox.HitboxSweep;
import org.unitego.seedoflight.api.hitbox.IHitboxSize;
import org.unitego.seedoflight.api.hitbox.RingCylinderSize;
import org.unitego.seedoflight.api.hitbox.SectorCylinderSize;
import org.unitego.seedoflight.api.hitbox.SphereSize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class HitboxContactTest {
	@Test
	public void staticContactUsesOverlapInsteadOfEitherCenter() {
		var pose = new HitboxGeometry.Pose(new BoxSize(2, 2, 2), Vec3.ZERO, Vec3.ZERO);
		var target = new AABB(0.75, -0.25, -0.25, 2, 0.25, 0.25);
		assertTrue(HitboxGeometry.intersects(pose, target));

		var contact = HitboxGeometry.contactPosition(pose, target);
		assertTrue(target.contains(contact));
		assertTrue(HitboxGeometry.boundingBox(pose).contains(contact));
	}

	@Test
	public void continuousSweepFindsContactBetweenDisjointEndpoints() {
		var size = new BoxSize(0.5, 0.5, 0.5);
		var from = new HitboxGeometry.Pose(size, new Vec3(-2, 0, 0), Vec3.ZERO);
		var to = new HitboxGeometry.Pose(size, new Vec3(2, 0, 0), Vec3.ZERO);
		var target = new AABB(-0.1, -0.15, -0.15, 0.1, 0.15, 0.15);

		var contact = HitboxSweep.contact(from, to, target);
		assertNotNull(contact);
		assertTrue(target.contains(contact));
		assertNull(HitboxSweep.contact(from, to, target.move(0, 2, 0)));
	}

	@Test
	public void rotatingBladeTouchesThinTargetBetweenEndpointPoses() {
		var size = new BoxSize(8, 0.002, 0.002);
		var start = new Pose(size, Vec3.ZERO, Vec3.ZERO);
		var end = new Pose(size, Vec3.ZERO, new Vec3(0, 0, 0.30));
		double angle = Math.toRadians(0.15);
		var target = AABB.ofSize(new Vec3(3.9 * Math.cos(angle), 3.9 * Math.sin(angle), 0), 0.0004, 0.0004, 0.0004);
		assertFalse(HitboxGeometry.intersects(start, target));
		assertFalse(HitboxGeometry.intersects(end, target));
		assertNotNull(HitboxSweep.contact(start, end, target));
		assertNull(HitboxSweep.contact(start, end, target.move(0, 0.02, 0)));
	}

	@Test
	public void angularMarginDoesNotHitPastTheSideOfABlade() {
		var size = new BoxSize(10, 0.02, 0.02);
		var from = new Pose(size, Vec3.ZERO, new Vec3(0, 45, 0));
		var to = new Pose(size, Vec3.ZERO, new Vec3(0, 45.002, 0));
		var center = new Vec3(4.01001 / Math.sqrt(2), 0, -3.98999 / Math.sqrt(2));
		assertFalse(HitboxSweep.intersects(from, to, AABB.ofSize(center, 0.000002, 0.000002, 0.000002)));
	}

	@Test
	public void angularMarginDoesNotCrossTheCircularHole() {
		var size = new RingCylinderSize(2, 2, 1);
		var from = new Pose(size, Vec3.ZERO, Vec3.ZERO);
		var to = new Pose(size, Vec3.ZERO, new Vec3(0.002, 0, 0));
		var target = AABB.ofSize(new Vec3(0.99999, 0, 0), 0.000002, 0.000002, 0.000002);
		assertNull(HitboxSweep.contact(from, to, target));
	}

	@Test
	public void angularMarginDoesNotCrossTheRectangularHole() {
		var size = new BoxRingCylinderSize(4, 2, 3, 1);
		var from = new Pose(size, Vec3.ZERO, Vec3.ZERO);
		var to = new Pose(size, Vec3.ZERO, new Vec3(0, 0.002, 0));
		var target = AABB.ofSize(new Vec3(0.99998, 0, 0.49), 0.000002, 0.000002, 0.000002);
		assertNull(HitboxSweep.contact(from, to, target));
	}

	@Test
	public void shrinkingAndTranslatingBoxUsesDimensionsAtTheSameTime() {
		var from = new Pose(new BoxSize(2, 2, 1), Vec3.ZERO, Vec3.ZERO);
		var to = new Pose(new BoxSize(2, 0, 1), new Vec3(1, 0, 0), Vec3.ZERO);
		// 右上角沿 x + y = 2 运动，段内最大盒会错误覆盖此线外的一条带。
		var miss = new AABB(1.517, 0.494, -0.01, 1.519, 0.496, 0.01);
		var hit = miss.move(0, -0.02, 0);
		assertNull(HitboxSweep.resizingContact(from, to, miss));
		assertNotNull(HitboxSweep.resizingContact(from, to, hit));
		assertNull(HitboxSweep.contact(from, to, hit));
	}

	@Test
	public void sphereRoundsCornersAndFindsFirstContactAtHighSpeed() {
		var sphere = new SphereSize(0.5);
		var start = new Pose(sphere, new Vec3(-1000, 0.3, 0.3), Vec3.ZERO);
		var finish = new Pose(sphere, new Vec3(1000, 0.3, 0.3), new Vec3(75, 120, -30));
		var target = new AABB(0, -1, -1, 0.001, 0, 0);
		var contact = HitboxSweep.contact(start, finish, target);
		assertNotNull(contact);
		assertEquals(0, contact.distanceTo(Vec3.ZERO), 1.0E-8);
		assertNull(HitboxSweep.contact(start, finish, target.move(0, -0.1, -0.1)));
	}

	@Test
	public void thinRingsCrossBetweenSamplesAndRetainTheirHoles() {
		for (var ring : List.<IHitboxSize>of(new RingCylinderSize(1, 0.05, 0.0005),
				new BoxRingCylinderSize(2, 0.05, 2, 0.0005))) {
			var start = new Pose(ring, Vec3.ZERO, Vec3.ZERO);
			var finish = new Pose(ring, new Vec3(0.02, 0, 0), Vec3.ZERO);
			var wall = AABB.ofSize(new Vec3(1.01, 0, 0), 0.0002, 0.0002, 0.0002);
			assertFalse(HitboxGeometry.intersects(start, wall));
			assertFalse(HitboxGeometry.intersects(finish, wall));
			assertNotNull(HitboxSweep.contact(start, finish, wall));
			assertNull(HitboxSweep.contact(start, finish, wall.move(-1, 0, 0)));
		}
	}

	@Test
	public void rotatingTheCircularRingAroundItsAxisDoesNotEnlargeItsWall() {
		var ring = new RingCylinderSize(1, 0.2, 0.2);
		var from = new Pose(ring, Vec3.ZERO, Vec3.ZERO);
		var to = new Pose(ring, Vec3.ZERO, new Vec3(0, 45, 0));
		var outside = new AABB(0.99, -0.05, 0.3, 1.15, 0.05, 1.05);
		assertFalse(HitboxGeometry.intersects(to, outside));
		assertNull(HitboxSweep.contact(from, to, outside));
		assertNotNull(HitboxSweep.contact(from, to, outside.move(-0.08, 0, 0)));
	}

	@Test
	public void tiltedBoxRingRejectsTargetSeparatedAlongAnEdgeCrossAxis() {
		var ring = new BoxRingCylinderSize(2, 0.24, 1.6, 0.18);
		var pose = new Pose(ring, Vec3.ZERO, new Vec3(30, 35, 20));
		var outside = AABB.ofSize(new Vec3(1, 0.2, 0.9), 0.2, 0.6, 0.8);
		// 世界 Y 轴与盒体局部 X 轴的叉积方向上，两者相距约 0.141 格。
		assertTrue(HitboxGeometry.boundingBox(pose).intersects(outside));
		assertFalse(HitboxGeometry.intersects(pose, outside));
		assertNull(HitboxSweep.contact(pose, pose, outside));
	}

	@Test
	public void contactFromEitherDirectionBelongsToTheTarget() {
		var size = new BoxSize(0.5, 0.5, 0.5);
		var rotation = new Vec3(10, 30, 25);
		var left = new Pose(size, new Vec3(-4, 0, 0), rotation);
		var right = new Pose(size, new Vec3(4, 0, 0), rotation);
		var target = AABB.ofSize(Vec3.ZERO, 1, 1, 1);
		var forward = HitboxSweep.contact(left, right, target);
		var backward = HitboxSweep.contact(right, left, target);
		assertNotNull(forward);
		assertNotNull(backward);
		assertTrue(target.contains(forward));
		assertTrue(target.contains(backward));
		assertEquals(target.minX, forward.x, 1.0E-8);
		assertEquals(target.maxX, backward.x, 1.0E-8);
	}

	@Test
	public void impactPointIsStableNearTheWorldBorder() {
		// 该斜向变尺寸轨迹的首次接触落在盒棱上。
		var rotation = new Vec3(61.6871730556, -114.2448743232, -156.3480433872);
		var size = new BoxSize(0.7522185046, 0.13, 1.4349950332);
		var endSize = new BoxSize(size.width() * 0.7, 0.15, size.depth() * 1.2);
		var start = new Vec3(1.174084496, -1.3754401697, -1.09290045);
		var finish = new Vec3(-3.50612115, -0.4186668478, 1.290076222);
		var near = AABB.ofSize(Vec3.ZERO, 0.8, 1.8, 0.8);
		var offset = new Vec3(29000000, 50, 29000000);
		var local = HitboxSweep.resizingContact(new Pose(size, start, rotation), new Pose(endSize, finish, rotation), near);
		var far = near.move(offset);
		var from = new Pose(size, start.add(offset), rotation);
		var to = new Pose(endSize, finish.add(offset), rotation);
		assertTrue(HitboxSweep.intersectsResizingBox(from, to, far));
		var contact = HitboxSweep.resizingContact(from, to, far);
		assertNotNull(local);
		assertNotNull(contact);
		assertTrue(far.contains(contact));
		assertEquals(0, local.distanceTo(contact.subtract(offset)), 1.0E-7);
	}

	@Test
	public void sampledTrajectoryOnlyConnectsTheSelectedIntervals() {
		var size = new BoxSize(0.2, 0.2, 0.2);
		var start = new Pose(size, new Vec3(-3, 0, 0), Vec3.ZERO);
		var end = new Pose(size, new Vec3(3, 0, 0), Vec3.ZERO);
		var target = AABB.ofSize(Vec3.ZERO, 0.02, 0.1, 0.1);
		assertNull(HitboxSweep.prepare(start, end, List.of(end), false).contact(target));
		assertNull(HitboxSweep.prepare(null, end, List.of(end), true).contact(target));
		assertNotNull(HitboxSweep.prepare(start, end, List.of(end), true).contact(target));
		assertNotNull(HitboxSweep.prepare(null, end, List.of(start, end), true).contact(target));
	}

	@Test
	public void rotationBoundsEncloseIntermediateCornersDuringResizeAndWrapping() {
		var from = new Pose(new BoxSize(7, 0.1, 0.2), new Vec3(-1, 0, 2), new Vec3(-30, 165, 20));
		var to = new Pose(new BoxSize(0.2, 3, 1), new Vec3(2, 1, -2), new Vec3(40, -165, -55));
		var bounds = HitboxSweep.bounds(from, to);
		for (int step = 0; step <= 100; step++) {
			double t = step / 100.0;
			var center = from.position().lerp(to.position(), t);
			var rotation = from.rotation().add(70 * t, 30 * t, -75 * t);
			for (int corner = 0; corner < 8; corner++) {
				var local = new Vec3(((corner & 1) == 0 ? -0.5 : 0.5) * (7 - 6.8 * t),
						((corner & 2) == 0 ? -0.5 : 0.5) * (0.1 + 2.9 * t),
						((corner & 4) == 0 ? -0.5 : 0.5) * (0.2 + 0.8 * t));
				assertTrue(bounds.contains(center.add(HitboxGeometry.rotate(local, rotation.x, rotation.y, rotation.z))));
			}
		}
	}

	@Test
	public void otherConvexShapesCrossBetweenDisjointEndpoints() {
		var target = AABB.ofSize(new Vec3(0, 0, 0.25), 0.1, 0.1, 0.1);
		for (var size : List.<IHitboxSize>of(new CylinderSize(0.6, 0.5), new ConeSize(1, 70),
				new EllipsoidSize(0.3, 0.2, 0.5), new SectorCylinderSize(0.7, 0.5, 80))) {
			var from = new Pose(size, new Vec3(-2, 0, 0), Vec3.ZERO);
			var to = new Pose(size, new Vec3(2, 0, 0), Vec3.ZERO);
			assertNotNull(HitboxSweep.contact(from, to, target), size.toString());
			assertNull(HitboxSweep.contact(from, to, target.move(0, 1, 0)), size.toString());
		}
	}
}
