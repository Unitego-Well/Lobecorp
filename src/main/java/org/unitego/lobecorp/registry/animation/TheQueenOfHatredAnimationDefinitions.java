package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.behavior.LcBonePitchBehavior;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;

public interface TheQueenOfHatredAnimationDefinitions {
	public static final String UPPER_BODY = "up_body";
	public static final Identifier RESOURCE = Lobecorp.id("entity/the_queen_of_hatred");
	public static final Identifier LASER_EFFECT = Lobecorp.id("the_queen_of_hatred/laser_spell");
	public static final Identifier STAR_EFFECT = Lobecorp.id("the_queen_of_hatred/star_beam_spell");
	public static final String AIM_PITCH = "q.head_x_rotation";
	public static final LcAnimationDefinitionRef LASER = register("the_queen_of_hatred/laser", "aim", BeamKind.LASER);
	public static final LcAnimationDefinitionRef LASER_PHASE_TWO = register("the_queen_of_hatred/laser_phase_two", "aim2", BeamKind.LASER);
	public static final LcAnimationDefinitionRef STAR_BEAM = register("the_queen_of_hatred/star_beam", "aim", BeamKind.STAR);
	public static final LcAnimationDefinitionRef STAR_BEAM_PHASE_TWO = register("the_queen_of_hatred/star_beam_phase_two", "aim2", BeamKind.STAR);

	public static void init() {
	}

	private static LcAnimationDefinitionRef register(String path, String clip, BeamKind kind) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), () -> new BeamDefinition(clip, kind));
	}

	public static boolean isBeam(Identifier id) {
		return LcAnimationDefinitions.find(id).filter(BeamDefinition.class::isInstance).isPresent();
	}

	public static boolean isStarBeam(Identifier id) {
		return LcAnimationDefinitions.find(id).filter(TheQueenOfHatredAnimationDefinitions::isStarBeam).isPresent();
	}

	public static boolean isStarBeam(LcAnimationDefinitionRef reference) {
		return isStarBeam(reference.resolve());
	}

	private static boolean isStarBeam(LcAnimationDefinition definition) {
		return definition instanceof BeamDefinition beam && beam.kind == BeamKind.STAR;
	}

	/// 服务端姿态和客户端逐帧显示共享纯俯仰计算，不在客户端执行动画行为回调。
	public static LcSkeletalPose aimPose(LcSkeletalPose pose, float pitchDegrees) {
		return LcBonePitchBehavior.applyPitch(pose, UPPER_BODY, pitchDegrees);
	}

	public enum BeamKind { LASER, STAR }

	public static class BeamDefinition extends LcAnimationDefinition {
		private final BeamKind kind;

		private BeamDefinition(String animation, BeamKind kind) {
			super(LcAnimationDefinition.wrap(RESOURCE, RESOURCE, animation)
					.poseSampler((queries, pose) -> aimPose(pose, (float) queries.get(AIM_PITCH)))
					.effect(kind == BeamKind.STAR ? STAR_EFFECT : LASER_EFFECT));
			this.kind = kind;
		}
	}
}
