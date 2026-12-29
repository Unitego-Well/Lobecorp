package org.unitego.lobecorp.world.hitbox.geometry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.seedoflight.api.animation.player.LcPlayerItemTransform;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.seedoflight.api.hitbox.BoxSize;
import org.unitego.seedoflight.api.hitbox.HitboxGeometry.Pose;
import org.unitego.seedoflight.api.hitbox.HitboxSweep;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DaredevilOpeningHitTest {
	@Test
	public void sixRegisteredLeftMotionsMirrorTheRootAndTheBladeLocator() throws IOException {
		var motions = new ArrayList<>(EgoWeaponAnimationDefinitions.DAREDEVIL_COMBO);
		motions.add(EgoWeaponAnimationDefinitions.DAREDEVIL_SPECIAL);
		assertEquals(6, motions.size());
		var model = resource("models/entity/player/player.geo.json");
		var animation = resource("animations/entity/player/life_for_a_daredevil.animation.json");
		var skeleton = LcSkeleton.parse(model);
		for (var motion : motions) {
			var right = motion.forArm(HumanoidArm.RIGHT).resolve();
			var left = motion.forArm(HumanoidArm.LEFT).resolve();
			var root = Objects.requireNonNull(right.rootMotion());
			assertSame(root, left.rootMotion());
			assertTrue(root.localSpace());
			assertEquals(Set.of(LcRootMotion.Axis.X, LcRootMotion.Axis.Z), root.axes());
			var source = LcAnimationContent.of(right.modelId(), right.animationId(), model, animation);
			var normal = right.clip(LcGeckoResources.prepareServerContent(right.derive(source)));
			var mirror = left.clip(LcGeckoResources.prepareServerContent(left.derive(source)));
			var rightBone = LcPlayerItemTransform.bone(HumanoidArm.RIGHT);
			var leftBone = LcPlayerItemTransform.bone(HumanoidArm.LEFT);
			assertTrue(normal.channels().containsKey(rightBone));
			assertTrue(mirror.channels().containsKey(leftBone));
			for (int frame = 0; frame <= 12; frame++) {
				double time = normal.durationSeconds() * frame / 12.0;
				var original = normal.sample(time, _ -> 0);
				var reflected = mirror.sample(time, _ -> 0);
				assertMirrored(original.get(root.bone()).position(), reflected.get(root.bone()).position());
				var rightTip = skeleton.anchorMatrix(original, rightBone, rightBone, LcTransform.identity()).translate(0, 0, .85);
				var leftTip = skeleton.anchorMatrix(reflected, leftBone, leftBone, LcTransform.identity()).translate(0, 0, .85);
				assertMirrored(LcTransform.fromMatrix(rightTip).position(), LcTransform.fromMatrix(leftTip).position());
			}
		}
	}

	private static void assertMirrored(Vec3 right, Vec3 left) {
		assertEquals(-right.x, left.x, 0.00001);
		assertEquals(right.y, left.y, 0.00001);
		assertEquals(right.z, left.z, 0.00001);
	}

	@Test
	public void openingSlashFinishesAgainstBothTargetSizes() throws IOException {
		var skeleton = LcSkeleton.parse(resource("models/entity/player/player.geo.json"));
		var clip = LcAnimationClip.parse(resource("animations/entity/player/life_for_a_daredevil.animation.json"), "attack");
		var first = sample(skeleton, clip, 0.2, 0.25);
		var last = sample(skeleton, clip, 0.25, Math.nextDown(0.3));
		var fast = sample(skeleton, clip, 0.2, Math.nextDown(0.3));
		// 两种目标的近侧面都贴着玩家的 z = 0.3 边界，大框只向远侧扩展。
		for (var target : List.of(new AABB(0, 0, 0.3, 0.6, 1.8, 0.9), new AABB(0, 0, 0.3, 2, 3, 2.3))) {
			assertNull(first.contact(target));
			assertNotNull(last.contact(target));
			assertNotNull(fast.contact(target));
			assertNull(fast.contact(target.move(0, 0, 5)));
		}
	}

	private static HitboxSweep sample(LcSkeleton skeleton, LcAnimationClip clip, double from, double to) {
		List<Pose> poses = new ArrayList<>();
		for (int index = 0; index < 5; index++) {
			var pose = clip.sample(from + (to - from) * index / 4, _ -> 0);
			var root = pose.get("root");
			pose = pose.withBone("root", new LcTransform(new Vec3(0, root.position().y, 0), root.rotation(), root.scale()));
			var frame = LcTransform.fromMatrix(skeleton.anchorMatrix(pose, "right_item", "right_item", LcTransform.identity())
					.translate(0, 0, 0.65));
			var rotation = frame.rotation().getEulerAnglesZYX(new Vector3f());
			poses.add(new Pose(new BoxSize(0.4, 0.4, 1.9), frame.position(),
					new Vec3(Math.toDegrees(rotation.x), Math.toDegrees(rotation.y), Math.toDegrees(rotation.z))));
		}
		return HitboxSweep.prepare(null, poses.getLast(), poses, true);
	}

	private static String resource(String path) throws IOException {
		try (var stream = Objects.requireNonNull(DaredevilOpeningHitTest.class.getResourceAsStream("/data/lobecorp/geckolib/" + path))) {
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
