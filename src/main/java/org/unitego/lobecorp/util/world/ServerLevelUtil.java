package org.unitego.lobecorp.util.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ServerLevelUtil {
	private ServerLevelUtil() {
	}

	public static List<ServerLevel> unloadedLevels(MinecraftServer server, Set<? extends Level> tracked) {
		if (tracked.isEmpty()) {
			return List.of();
		}

		List<ServerLevel> unloaded = null;
		for (var level : tracked) {
			if (!(level instanceof ServerLevel candidate) || candidate.getServer() != server
					|| server.getLevel(candidate.dimension()) == candidate) {
				continue;
			}

			if (unloaded == null) {
				unloaded = new ArrayList<>();
			}
			unloaded.add(candidate);
		}

		return unloaded == null ? List.of() : List.copyOf(unloaded);
	}
}
