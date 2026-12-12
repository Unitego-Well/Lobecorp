package org.unitego.lobecorp.world.horde;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class HordeMemberTracking {
	private final Map<UUID, Mob> hidden = new LinkedHashMap<>();
	private final Set<Mob> diskClaims = Collections.newSetFromMap(new WeakHashMap<>());

	public void joined(Mob mob) {
		hidden.remove(mob.getUUID());
	}

	public boolean hasOtherHiddenMember(Mob mob) {
		Mob other = hidden.get(mob.getUUID());
		return other != null && other != mob && !other.isRemoved();
	}

	public void awaitDiskClaim(Mob mob) {
		diskClaims.add(mob);
	}

	public boolean awaitingDiskClaim(Mob mob) {
		return diskClaims.contains(mob);
	}

	public void confirmDiskClaims(Consumer<Mob> claimed) {
		if (diskClaims.isEmpty()) {
			return;
		}

		for (Mob mob : diskClaims.stream().sorted(Comparator.comparing(Mob::getUUID)).toList()) {
			if (mob.isRemoved() || !(mob.level() instanceof ServerLevel level)) {
				diskClaims.remove(mob);
				continue;
			}

			var visible = level.getEntity(mob.getUUID());
			if (visible != null) {
				try {
					if (visible == mob && mob.isAlive()) {
						claimed.accept(mob);
					}
				} finally {
					diskClaims.remove(mob);
				}
			}
		}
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
