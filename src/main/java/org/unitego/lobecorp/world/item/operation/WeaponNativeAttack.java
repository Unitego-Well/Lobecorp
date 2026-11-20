package org.unitego.lobecorp.world.item.operation;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

public interface WeaponNativeAttack {
	static boolean active(Player player) {
		var operations = player.getExistingDataOrNull(LcAttachmentTypes.ITEM_OPERATIONS);
		return operations != null && operations.nativeAttack;
	}

	static void run(Player player, Entity target) {
		var operations = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		boolean previous = operations.nativeAttack;
		operations.nativeAttack = true;
		try {
			player.attack(target);
		} finally {
			operations.nativeAttack = previous;
		}
	}
}
