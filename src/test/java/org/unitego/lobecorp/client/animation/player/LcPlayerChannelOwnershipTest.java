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
import java.util.List;
import java.util.UUID;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LcPlayerChannelOwnershipTest {
	@Test
	public void authoredChannelsPreserveBaseAndApplyDeclaredBlendType() {
		var reference = pose(0, 0, 0, 0);
		var base = pose(.4f, .7f, .5f, 3);
		var target = pose(.2f, .3f, 0, 0);
		var channels = Map.of("head", Set.of(Channel.ROTATION), "right_arm", Set.of(Channel.ROTATION));
		var result = LcPlayerPoseContribution.of(target, LcPlayerAnimationPolicy.fullOverride(), null, channels)
				.apply(base, reference);
		assertEquals(.2f, result.parts().get("head").xRot(), .00001);
		assertEquals(.3f, result.parts().get("right_arm").xRot(), .00001);
		assertEquals(.5f, result.parts().get("left_leg").xRot(), .00001);
		assertEquals(3, result.parts().get("right_arm").x(), .00001);
	}

	@Test
	public void movingLegMaskBlendsWithTheUnderlyingPoseAndPreservesTheArm() {
		var base = pose(0, 0, 0.2F, 0);
		var target = pose(0, 0.7F, 1, 0);
		for (double weight : new double[]{1, 0.5, 0, 0.5, 1}) {
			var result = LcPlayerPoseContribution.of(target, LcPlayerAnimationPolicy.fullOverride(), null, null, Map.of("left_leg", weight))
					.apply(base, base);
			assertEquals(0.2 + 0.8 * weight, result.parts().get("left_leg").xRot(), 0.00001);
			assertEquals(0.7, result.parts().get("right_arm").xRot(), 0.00001);
		}
	}

	@Test
	public void existingRotationRegressions() {
		LcPlayerRotationRegression.main(new String[0]);
	}

	@Test
	public void headUsesTheSameBlendTypeAsTheOtherBones() {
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
			boolean additive = blend == LcControllerBlendType.ADDITIVE;
			assertEquals(additive ? 11.5 : 7, result.parts().get("head").x(), .00001);
			assertEquals(additive ? .5 : .3, result.parts().get("head").xRot(), .00001);
			assertEquals(additive ? 4 : 2.5, result.parts().get("head").xScale(), .00001);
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
		assertEquals(.65, result.xRot(), .00001);
		assertEquals(3.75, result.xScale(), .00001);
	}

	@Test
	public void sameLayerReplacementMixesDisjointTracksAndRapidReversal() {
		var mixer = new LcPlayerAnimationMixer();
		var base = pose(0, 0, 0, 0);
		var policy = LcPlayerAnimationPolicy.fullOverride().withFadeTicks(4, 4);
		var first = input(pose(.4F, .8F, 0, 3), policy,
				Map.of("head", Set.of(Channel.ROTATION), "right_arm", Set.of(Channel.TRANSLATION), "left_leg", Set.of(Channel.ROTATION)));
		var second = input(pose(.4F, 1, .6F, 9), policy,
				Map.of("head", Set.of(Channel.ROTATION), "right_arm", Set.of(Channel.ROTATION)));
		mixer.mix(base, base, List.of(first), 0);
		var before = mixer.mix(base, base, List.of(first), 4);
		assertEquals(before, mixer.mix(base, base, List.of(second), 5));
		var halfway = mixer.mix(base, base, List.of(second), 7);
		assertEquals(1.5, halfway.parts().get("right_arm").x(), .00001);
		assertEquals(.5, halfway.parts().get("right_arm").xRot(), .00001);
		assertEquals(.4, halfway.parts().get("head").xRot(), .00001);
		assertEquals(halfway, mixer.mix(base, base, List.of(first), 7));
		assertEquals(before, mixer.mix(base, base, List.of(first), 11));
	}

	@Test
	public void lateEnterAndStopUseTheDisplayedArmAndTheLiveLowerLayer() {
		var mixer = new LcPlayerAnimationMixer();
		var base = pose(0, 0, 0, 0);
		var ready = LcPlayerAnimationPolicy.fullOverride().withLayer(PlayerAnimationLayers.POSTURE);
		var action = LcPlayerAnimationPolicy.fullOverride().withLayer(PlayerAnimationLayers.ACTION).withFadeTicks(2, 4);
		var arm = Map.of("right_arm", Set.of(Channel.ROTATION));
		var posture = input(pose(0, .2F, 0, 0), ready, arm);
		var attack = input(pose(0, 1.2F, 0, 0), action, arm);
		mixer.mix(base, base, List.of(posture), 0);
		var entry = mixer.mix(base, base, List.of(posture, attack), 1);
		assertEquals(.2, entry.parts().get("right_arm").xRot(), .00001);
		var before = mixer.mix(base, base, List.of(posture, attack), 3);
		var stopped = new LcPlayerAnimationMixer.Input(attack.id(), 0, true, 1, .75,
				pose(0, -1.4F, 0, 0), action, arm, Map.of());
		assertEquals(before, mixer.mix(base, base, List.of(posture, stopped), 4));
		var moving = new LcPlayerAnimationMixer.Input(posture.id(), 0, false, 1, 0,
				pose(0, .6F, 0, 0), ready, arm, Map.of());
		var halfway = mixer.mix(base, base, List.of(moving), 6);
		assertEquals(.9, halfway.parts().get("right_arm").xRot(), .00001);
		assertEquals(.6, mixer.mix(base, base, List.of(moving), 8).parts().get("right_arm").xRot(), .00001);
	}

	private static LcPlayerAnimationMixer.Input input(LcPlayerModelPose pose, LcPlayerAnimationPolicy policy,
	                                                  Map<String, Set<Channel>> channels) {
		return new LcPlayerAnimationMixer.Input(UUID.randomUUID(), 0, false, 1, 0, pose, policy, channels, Map.of());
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
