package org.unitego.lobecorp.registry.animation;

import org.unitego.egocurios.EgoCurios;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBackAnimation;

public interface EgoCurioAnimationDefinitions {
	LcAnimationDefinitionRef COMPREHENSION_BACK = LcAnimationDefinitions.register(EgoCurios.id("curio/comprehension_back"), () ->
			LcAnimationDefinition.wrap(EgoCurios.id("curio/comprehension_back_curios"),
					EgoCurios.id("curio/comprehension_back_curios"), "idle")
					.poseSampler(ComprehensionBackAnimation::sample)
					.build());

	static void init() {
	}
}
