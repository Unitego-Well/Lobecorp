package org.unitego.lobecorp.client.animation.player;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.*;

public class SolemnAnimationSequenceTest {
	private static final Set<String> BONES = Set.of("body", "head", "right_arm", "left_arm", "right_item",
			"left_item", "right_leg", "left_leg");

	@Test
	public void heldClipsAdvanceAndShotReturnsToAimInBothStances() throws IOException {
		String resource = "/data/lobecorp/geckolib/animations/entity/player/solemn_lament.animation.json";
		try (var stream = Objects.requireNonNull(getClass().getResourceAsStream(resource))) {
			var clips = LcAnimationClip.parseAll(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).clips();
			for (var stance : List.of("single", "double")) {
				var idle = clips.get(stance + "_idle");
				var run = clips.get(stance + "_run");
				for (var clip : List.of(idle, run)) {
					assertTrue(clip.looping());
					var initial = clip.sample(0, _ -> 0).rotationAngles("right_arm");
					var later = clip.sample(clip.durationSeconds() / 2, _ -> 0).rotationAngles("right_arm");
					assertTrue(initial.distanceTo(later) > .001, clip.animation().name() + "：时长=" + clip.durationSeconds() + "，首帧=" + initial + "，中帧=" + later);
				}
				var aim = clips.get(stance + "_fire_1");
				var shot = clips.get(stance + "_fire_2");
				var lower = clips.get(stance + "_fire_3");
				assertTrue(shot.holdsLastFrame());
				assertEquals(stance.equals("single") ? .5 : .625, shot.durationSeconds(), .00001);
				var aimed = aim.sample(aim.durationSeconds(), _ -> 0);
				var shotEnd = shot.sample(shot.durationSeconds(), _ -> 0);
				var lowerStart = lower.sample(0, _ -> 0);
				assertEquals(BONES, lowerStart.bones().keySet(), stance);
				assertEquals(BONES, shotEnd.bones().keySet(), stance);
				for (var bone : BONES) {
					var label = stance + " " + bone;
					assertPose(aimed.get(bone), shotEnd.get(bone), label + " aim→shot");
					assertPose(shotEnd.get(bone), lowerStart.get(bone), label + " shot→lower");
				}
				assertLowerMovesSmoothly(lower, stance);
			}
		}
	}

	private static void assertPose(LcTransform expected, LcTransform actual, String label) {
		assertEquals(0, expected.position().distanceTo(actual.position()), 0.0001, label + " position");
		assertEquals(0, rotationDegrees(expected, actual), 0.15, label + " rotation");
	}

	private static void assertLowerMovesSmoothly(LcAnimationClip lower, String stance) {
		var prior = lower.sample(0, _ -> 0);
		for (int frame = 1; frame <= 6; frame++) {
			var next = lower.sample(frame / 24.0, _ -> 0);
			for (var bone : BONES) {
				var label = stance + " " + bone + " frame " + frame;
				var before = prior.get(bone);
				var after = next.get(bone);
				assertTrue(before.position().distanceTo(after.position()) < 0.13, label + " position");
				assertTrue(rotationDegrees(before, after) < 45, label + " rotation");
				if (frame == 1 && bone.equals("right_arm")) {
					assertTrue(rotationDegrees(before, after) < 15, label + " first arm step");
				}
			}
			prior = next;
		}
	}

	private static double rotationDegrees(LcTransform first, LcTransform second) {
		var dot = Math.abs(first.rotation().dot(second.rotation()));
		return Math.toDegrees(2 * Math.acos(Math.min(1, dot)));
	}
}
