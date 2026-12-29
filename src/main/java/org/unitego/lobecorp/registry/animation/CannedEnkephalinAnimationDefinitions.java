package org.unitego.lobecorp.registry.animation;

import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.world.item.animation.CannedEnkephalinAnimation;
import org.unitego.seedoflight.api.animation.player.LcPlayerRig;

public interface CannedEnkephalinAnimationDefinitions {
	public static final LcAnimationDefinitionRef RIGHT = register("item/canned_enkephalin", CannedEnkephalinAnimationDefinitions::createRight);
	public static final LcAnimationDefinitionRef LEFT = register("item/canned_enkephalin_left", CannedEnkephalinAnimationDefinitions::createLeft);
	Identifier MODEL = LcPlayerRig.MODEL_ID;
	Identifier RIGHT_ANIMATION = Lobecorp.id("entity/player/canned_enkephalin");
	Identifier LEFT_ANIMATION = Lobecorp.id("entity/player/canned_enkephalin_left");

	public static void init() {
	}

	private static LcAnimationDefinitionRef register(String path, Supplier<LcAnimationDefinition> definition) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), definition);
	}

	private static LcAnimationDefinition createRight() {
		return create(RIGHT_ANIMATION);
	}

	private static LcAnimationDefinition createLeft() {
		return create(LEFT_ANIMATION);
	}

	private static LcAnimationDefinition create(Identifier animation) {
		return LcAnimationDefinition.wrap(MODEL, animation, "canned_enkephalin")
				.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withBones(Set.of("head", "right_arm", "left_arm"))
						.withSources(Map.of(LcPlayerAnimationSources.VANILLA_LOOK, 1.0))
						.withFirstPersonArms(true))
				.onTick(CannedEnkephalinAnimation::tick).onStop(CannedEnkephalinAnimation::finish).build();
	}
}
