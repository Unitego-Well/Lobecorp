package org.unitego.lobecorp.events;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;

public class EntitySkillEffectEvents {
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel serverLevel) {
			SkillVirtualEntities.tick(serverLevel);
		}
	}
}
