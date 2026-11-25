package org.unitego.lobecorp.world.horde;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class HordeMemberTracking {
	private final Map<UUID, Mob> hidden = new LinkedHashMap<>();

	public void joined(Mob mob) {
		hidden.remove(mob.getUUID());
	}

	public void left(Mob mob, BiConsumer<Mob, Entity.RemovalReason> removed) {
		var reason = mob.getRemovalReason();
		if (reason == null) {
			hidden.put(mob.getUUID(), mob);
			return;
		}

		hidden.remove(mob.getUUID(), mob);
		removed.accept(mob, reason);
	}

	public void refresh(Consumer<Mob> visible, BiConsumer<Mob, Entity.RemovalReason> removed) {
		if (hidden.isEmpty()) {
			return;
		}

		for (Mob mob : List.copyOf(hidden.values())) {
			var reason = mob.getRemovalReason();
			if (reason != null) {
				if (hidden.remove(mob.getUUID(), mob)) {
					removed.accept(mob, reason);
				}
			} else if (mob.level() instanceof ServerLevel level && level.getEntity(mob.getUUID()) == mob
					&& hidden.remove(mob.getUUID(), mob)) {
				visible.accept(mob);
			}
		}
	}
}
