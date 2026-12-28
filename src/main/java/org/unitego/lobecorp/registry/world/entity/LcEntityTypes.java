package org.unitego.lobecorp.registry.world.entity;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;


public interface LcEntityTypes {
	static void init(IEventBus iEventBus) {
		TranslationRegistry.register("entity.ego_equipment.love_and_hate_star", "Love and Hate", "爱与恨");
		AbnormalitieEntityTypes.init();
		iEventBus.addListener((EntityAttributeCreationEvent _) -> EntityDangerLevels.declare());
	}
}
