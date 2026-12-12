package org.unitego.lobecorp.world.containment.work;

import net.minecraft.server.level.ServerPlayer;

public final class PlayerWorkerProfile implements WorkerProfile {
	private final ServerPlayer player;

	public PlayerWorkerProfile(ServerPlayer player) {
		this.player = player;
	}

	@Override
	public ServerPlayer workerEntity() {
		return player;
	}
}
