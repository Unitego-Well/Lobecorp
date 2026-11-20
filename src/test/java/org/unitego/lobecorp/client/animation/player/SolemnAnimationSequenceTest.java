package org.unitego.lobecorp.client.animation.player;

import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.pose.LcAnimationClip;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

public class SolemnAnimationSequenceTest {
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
				var aimed = aim.sample(aim.durationSeconds(), _ -> 0).rotationAngles("right_arm");
				assertEquals(0, aimed.distanceTo(shot.sample(shot.durationSeconds(), _ -> 0).rotationAngles("right_arm")), .001);
				assertEquals(0, aimed.distanceTo(lower.sample(0, _ -> 0).rotationAngles("right_arm")), .001);
			}
		}
	}
}
