package org.unitego.lobecorp.world.entity.state;

import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.UUID;

public record EntityStateSnapshot(int entityId, long revision,
                                  Map<Identifier, Map<UUID, Object>> entries) {
	public EntityStateSnapshot {
		entries = Map.copyOf(entries);
	}
}
