package org.unitego.lobecorp.registry.client.entity;

import org.unitego.lobecorp.event.EntityCorpseReverseEvent;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;

public interface EntityCorpseReverse {
	public static void onRegister(EntityCorpseReverseEvent event) {
		event.register(OrdealEntityTypes.SWEEPER.get());
	}
}
