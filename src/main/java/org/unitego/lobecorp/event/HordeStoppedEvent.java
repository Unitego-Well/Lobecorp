package org.unitego.lobecorp.event;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;
import org.unitego.lobecorp.world.horde.HordeInstance;

public class HordeStoppedEvent extends Event {
	private final MinecraftServer server;
	private final HordeInstance instance;

	public HordeStoppedEvent(MinecraftServer server, HordeInstance instance) {
		this.server = server;
		this.instance = instance;
	}

	public MinecraftServer server() {
		return server;
	}

	public HordeInstance instance() {
		return instance;
	}
}
