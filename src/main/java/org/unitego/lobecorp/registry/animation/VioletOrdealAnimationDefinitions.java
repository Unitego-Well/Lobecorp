package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;

public interface VioletOrdealAnimationDefinitions {
	Identifier BULLET_RESOURCE = Identifier.fromNamespaceAndPath("containment", "entity/fruit_bullet");
	Identifier BULLET_TEXTURE = Identifier.fromNamespaceAndPath("containment", "geckolib/textures/entity/fruit_bullet.png");
	LcAnimationDefinitionRef FRUIT_BULLET = LcAnimationDefinitions.register(Lobecorp.id("fruit_bullet/idle"), () ->
			LcAnimationDefinition.wrap(BULLET_RESOURCE, BULLET_RESOURCE, "bullet_idle").build());

	static void init() {
	}
}
