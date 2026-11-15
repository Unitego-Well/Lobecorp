package org.unitego.lobecorp.client.animation.player;

import net.minecraft.client.model.geom.PartPose;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.LcAnimationTransitionSettings;
import org.unitego.lobecorp.animation.LcControllerBlendType;
import org.unitego.lobecorp.animation.LcRotationTransitionMode;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy.Channel;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LcPlayerChannelOwnershipTest {
	@Test
	public void authoredChannelsPreserveBaseAndAddHeadLook() {
		var reference = pose(0, 0, 0, 0);
		var base = pose(.4f, .7f, .5f, 3);
		var target = pose(.2f, .3f, 0, 0);
		var channels = Map.of("head", Set.of(Channel.ROTATION), "right_arm", Set.of(Channel.ROTATION));
		var result = LcPlayerPoseContribution.of(target, LcPlayerAnimationPolicy.fullOverride(), null, channels)
				.apply(base, reference);
		assertEquals(.6f, result.parts().get("head").xRot(), .00001);
		assertEquals(.3f, result.parts().get("right_arm").xRot(), .00001);
		assertEquals(.5f, result.parts().get("left_leg").xRot(), .00001);
		assertEquals(3, result.parts().get("right_arm").x(), .00001);
	}

	@Test
	public void existingRotationRegressions() {
		LcPlayerRotationRegression.main(new String[0]);
	}

	@Test
	public void headAddsOnlyRotationInAllBlendModes() {
		var reference = head(1, 0, 1);
		var base = head(10, .4f, 2);
		var target = head(4, .2f, 3);
		var channels = Map.of("head", Set.of(Channel.TRANSLATION, Channel.ROTATION, Channel.SCALE));
		for (var blend : LcControllerBlendType.values()) {
			var policy = LcPlayerAnimationPolicy.fullOverride().withWeight(.5).withTransitions(
					new LcAnimationTransitionSettings(0, 0, LcTransitionMode.OVERLAP, LcTransitionMode.OVERLAP,
							LcRotationTransitionMode.NORMAL, LcRotationTransitionMode.NORMAL, LcTransitionMode.OVERLAP,
							LcRotationTransitionMode.NORMAL, blend));
			var result = LcPlayerPoseContribution.of(target, policy, null, channels).apply(base, reference);
			assertEquals(7, result.parts().get("head").x(), .00001);
			assertEquals(.5, result.parts().get("head").xRot(), .00001);
			assertEquals(2.5, result.parts().get("head").xScale(), .00001);
		}
	}

	@Test
	public void frozenHeadTransitionRetainsCorrectBaseFactors() {
		var reference = head(1, 0, 1);
		var base = head(10, .4f, 2);
		var target = head(4, .2f, 3);
		var channels = Map.of("head", Set.of(Channel.TRANSLATION, Channel.ROTATION, Channel.SCALE));
		var contribution = LcPlayerPoseContribution.blend(LcPlayerPoseContribution.identity(),
				LcPlayerPoseContribution.of(target, LcPlayerAnimationPolicy.fullOverride().withWeight(.5), null, channels),
				.5, LcTransitionMode.OVERLAP, LcRotationTransitionMode.NORMAL);
		var frozen = contribution.freeze(base, reference);
		var result = frozen.apply(head(14, .8f, 4), reference).parts().get("head");
		assertEquals(11.5, result.x(), .00001);
		assertEquals(.85, result.xRot(), .00001);
		assertEquals(3.75, result.xScale(), .00001);
	}

	private static LcPlayerModelPose head(float position, float rotation, float scale) {
		return new LcPlayerModelPose(Map.of("head", new PartPose(position, 0, 0, rotation, 0, 0, scale, 1, 1)));
	}

	private static LcPlayerModelPose pose(float head, float arm, float leg, float offset) {
		return new LcPlayerModelPose(Map.of(
				"head", new PartPose(0, 0, 0, head, 0, 0, 1, 1, 1),
				"right_arm", new PartPose(offset, 0, 0, arm, 0, 0, 1, 1, 1),
				"left_leg", new PartPose(0, 0, 0, leg, 0, 0, 1, 1, 1)));
	}
}
