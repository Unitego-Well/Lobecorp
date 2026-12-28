package org.unitego.lobecorp.registry.world.entity;

import org.unitego.lobecorp.world.containment.AbnormalityCatalog;
import org.unitego.seedoflight.api.combat.DangerRating.Grade;

public interface EntityDangerLevels {
	static void declare() {
		Grade.WAW.declare(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get());
		Grade.TETH.declare(AbnormalitieEntityTypes.TRAINING_RABBITS.get());
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var holder = AbnormalitieEntityTypes.CATALOG_STAND_INS.get(entry.id());
			if (holder != null) {
				Grade.valueOf(entry.dangerLevel().name()).declare(holder.get());
			}
		}
	}
}
