package org.unitego.lobecorp.events;

import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;

public class EntityDangerLevelEvents {
	public static void initialize(EntityJoinLevelEvent event) {
		var entity = event.getEntity();
		var existing = entity.getExistingDataOrNull(LcAttachmentTypes.DANGER_LEVEL);
		if (event.getLevel().isClientSide() || event.loadedFromDisk()
				|| existing != null && existing.initialized()) {
			return;
		}

		DangerLevelUtil.get(entity.getType()).ifPresent(level -> DangerLevelUtil.set(entity, level));
	}
}
