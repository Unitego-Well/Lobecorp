package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.behavior.LcBonePitchBehavior;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;

import java.util.Set;
import java.util.function.Supplier;

public interface TheQueenOfHatredAnimationDefinitions {
	public static final LcAnimationDefinitionRef LASER = register("the_queen_of_hatred/laser", () -> create("aim", TheQueenOfHatredAnimationDefinitions.LASER_EFFECT));
	public static final LcAnimationDefinitionRef LASER_PHASE_TWO = register("the_queen_of_hatred/laser_phase_two", () -> create("aim2", TheQueenOfHatredAnimationDefinitions.LASER_EFFECT));
	public static final LcAnimationDefinitionRef STAR_BEAM = register("the_queen_of_hatred/star_beam", () -> create("aim", TheQueenOfHatredAnimationDefinitions.STAR_EFFECT));
	public static final LcAnimationDefinitionRef STAR_BEAM_PHASE_TWO = register("the_queen_of_hatred/star_beam_phase_two", () -> create("aim2", TheQueenOfHatredAnimationDefinitions.STAR_EFFECT));
	public static final String UPPER_BODY = "up_body";
	Identifier RESOURCE = Lobecorp.id("entity/the_queen_of_hatred");
	Identifier LASER_EFFECT = Lobecorp.id("the_queen_of_hatred/laser_spell");
	Identifier STAR_EFFECT = Lobecorp.id("the_queen_of_hatred/star_beam_spell");
	String AIM_PITCH = "q.head_x_rotation";
	Set<LcAnimationDefinitionRef> BEAMS = Set.of(LASER, LASER_PHASE_TWO, STAR_BEAM, STAR_BEAM_PHASE_TWO);

	public static void init() {
	}

	private static LcAnimationDefinitionRef register(String path, Supplier<LcAnimationDefinition> definition) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), definition);
	}

	public static boolean isBeam(Identifier id) {
		return BEAMS.stream().anyMatch(reference -> reference.id().equals(id));
	}

	public static boolean isStarBeam(Identifier id) {
		return id.equals(STAR_BEAM.id()) || id.equals(STAR_BEAM_PHASE_TWO.id());
	}

	public static boolean isStarBeam(LcAnimationDefinitionRef reference) {
		return reference == STAR_BEAM || reference == STAR_BEAM_PHASE_TWO;
	}

	private static LcAnimationDefinition create(String animation, Identifier effect) {
		return LcAnimationDefinition.wrap(RESOURCE, RESOURCE, animation)
				.poseSampler((queries, pose) -> aimPose(pose, (float) queries.get(AIM_PITCH)))
				.effect(effect)
				.build();
	}

	/// 服务端姿态和客户端逐帧显示共享纯俯仰计算，不在客户端执行动画行为回调。
	public static LcSkeletalPose aimPose(LcSkeletalPose pose, float pitchDegrees) {
		return LcBonePitchBehavior.applyPitch(pose, UPPER_BODY, pitchDegrees);
	}
}
