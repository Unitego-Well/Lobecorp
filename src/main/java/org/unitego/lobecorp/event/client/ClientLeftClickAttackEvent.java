package org.unitego.lobecorp.event.client;

import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.Event;

/// 客户端左键命中实体或空挥，不包含方块挖掘。
public final class ClientLeftClickAttackEvent extends Event {
	private final LocalPlayer player;
	private boolean vanillaAttackConsumed;

	public ClientLeftClickAttackEvent(LocalPlayer player) {
		this.player = player;
	}

	public LocalPlayer player() {
		return player;
	}

	public void consumeVanillaAttack() {
		vanillaAttackConsumed = true;
	}

	public boolean isVanillaAttackConsumed() {
		return vanillaAttackConsumed;
	}
}
