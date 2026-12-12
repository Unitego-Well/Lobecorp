package org.unitego.lobecorp.registry.animation;

import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBackAnimation;

public interface EgoCurioAnimationDefinitions {
	LcAnimationDefinitionRef COMPREHENSION_BACK = LcAnimationDefinitions.register(Lobecorp.id("curio/comprehension_back"), () ->
			LcAnimationDefinition.wrap(Lobecorp.id("curio/comprehension_back_curios"),
					Lobecorp.id("curio/comprehension_back_curios"), "idle")
					.poseSampler(ComprehensionBackAnimation::sample)
					.build());

	static void init() {
	}
}
