package org.unitego.lobecorp.world.item.operation;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public interface WeaponNativeAttack {
	ThreadLocal<Player> CURRENT = new ThreadLocal<>();

	static boolean active(Player player) {
		return CURRENT.get() == player;
	}

	static void run(Player player, Entity target) {
		var previous = CURRENT.get();
		CURRENT.set(player);
		try {
			player.attack(target);
		} finally {
			if (previous == null) {
				CURRENT.remove();
			} else {
				CURRENT.set(previous);
			}
		}
	}
}
