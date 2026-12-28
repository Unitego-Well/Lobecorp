package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;

import java.util.Objects;

public final class ToolBehavior {
	public static final Identifier RESEARCH_NOTES_TAG = Identifier.parse("containment:state.notes_from_a_crazed_researcher");

	public enum Mode {
		INSTANT, CHANNELLED, BORROWED
	}

	public enum Effect {
		NONE(null),
		MIRROR_OF_ADJUSTMENT(Mode.INSTANT),
		SKIN_PROPHECY(Mode.INSTANT),
		PORTRAIT_OF_ANOTHER_WORLD(Mode.INSTANT),
		OLD_FAITH_AND_PROMISE(Mode.INSTANT),
		BACKWARD_CLOCK(Mode.INSTANT),
		WE_CAN_CHANGE_ANYTHING(Mode.CHANNELLED),
		YOU_MUST_BE_HAPPY(Mode.CHANNELLED),
		RESEARCH_NOTES(Mode.BORROWED),
		BEHAVIOR_ADJUSTMENT(Mode.BORROWED);

		private final @Nullable Mode requiredMode;

		Effect(@Nullable Mode requiredMode) {
			this.requiredMode = requiredMode;
		}

		public boolean supports(Mode mode) {
			return requiredMode == null || requiredMode == mode;
		}
	}

	private final Mode mode;
	private final long duration;
	private final @Nullable Identifier stateTag;
	private final AbnormalityTrait interaction;
	private final Effect effect;

	public ToolBehavior(Mode mode, long duration, @Nullable Identifier stateTag, AbnormalityTrait interaction) {
		this(mode, duration, stateTag, interaction, Effect.NONE);
	}

	public ToolBehavior(Mode mode, long duration, @Nullable Identifier stateTag, AbnormalityTrait interaction, Effect effect) {
		this.mode = Objects.requireNonNull(mode);
		if (duration < 0 || mode != Mode.INSTANT && duration == 0) {
			throw new IllegalArgumentException("Invalid tool duration");
		}
		this.duration = duration;
		this.stateTag = stateTag;
		this.interaction = Objects.requireNonNull(interaction);
		this.effect = Objects.requireNonNull(effect);
		if (!effect.supports(mode)) {
			throw new IllegalArgumentException("Tool effect " + effect + " requires a different mode");
		}
	}

	public Mode mode() {
		return mode;
	}

	public Effect effect() {
		return effect;
	}
}
