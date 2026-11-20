package org.unitego.lobecorp.world.hitbox.geometry;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.pose.LcAnimationClip;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxGeometry.Pose;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class DaredevilOpeningHitTest {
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
