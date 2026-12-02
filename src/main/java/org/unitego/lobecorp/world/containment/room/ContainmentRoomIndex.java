package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.api.DangerLevel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class ContainmentRoomIndex {
	private static final Map<MinecraftServer, ContainmentRoomIndex> SERVERS = new WeakHashMap<>();

	private final Map<ResourceKey<Level>, DimensionRooms> dimensions = new HashMap<>();

	public static ContainmentRoomIndex get(MinecraftServer server) {
		return SERVERS.computeIfAbsent(server, ignored -> new ContainmentRoomIndex());
	}

	public static void blockUpdated(ServerLevel level, BlockPos position) {
		var index = SERVERS.get(level.getServer());
		if (index == null) {
			return;
		}

		var dimension = index.dimensions.get(level.dimension());
		if (dimension != null) {
			dimension.blockUpdated(position);
		}
	}

	public static void chunkChanged(ServerLevel level, ChunkPos chunk) {
		var index = SERVERS.get(level.getServer());
		if (index == null) {
			return;
		}

		var dimension = index.dimensions.get(level.dimension());
		if (dimension != null) {
			dimension.chunkChanged(chunk);
		}
	}

	public static void clear(ServerLevel level) {
		var index = SERVERS.get(level.getServer());
		if (index != null) {
			index.dimensions.remove(level.dimension());
		}
	}

	public static void clear(MinecraftServer server) {
		SERVERS.remove(server);
	}

	public void register(ResourceKey<Level> dimension, BlockPos core, ContainmentRoomSnapshot snapshot) {
		var rooms = dimensions.computeIfAbsent(dimension, ignored -> new DimensionRooms());
		rooms.register(core.immutable(), snapshot);
	}

	public void unregister(ResourceKey<Level> dimension, BlockPos core) {
		var rooms = dimensions.get(dimension);
		if (rooms != null) {
			rooms.unregister(core);
			if (rooms.snapshots.isEmpty()) {
				dimensions.remove(dimension);
			}
		}
	}

	public boolean isDirty(ResourceKey<Level> dimension, BlockPos core) {
		var rooms = dimensions.get(dimension);
		return rooms == null || !rooms.snapshots.containsKey(core) || rooms.dirty.contains(core);
	}

	public ContainmentRoomSnapshot validateAndTrack(ServerLevel level, BlockPos core, BlockPos interiorSeed,
	                                               DangerLevel requiredRating) {
		var snapshot = ContainmentRoomValidator.validate(level, interiorSeed, requiredRating);
		register(level.dimension(), core, snapshot);
		return snapshot;
	}

	private static class DimensionRooms {
		private final Map<BlockPos, ContainmentRoomSnapshot> snapshots = new HashMap<>();
		private final Map<ChunkPos, Set<BlockPos>> byChunk = new HashMap<>();
		private final Set<BlockPos> dirty = new HashSet<>();

		private void register(BlockPos core, ContainmentRoomSnapshot snapshot) {
			unregister(core);
			snapshots.put(core, snapshot);
			addToChunk(core, ChunkPos.containing(core));
			for (var chunk : snapshot.involvedChunks()) {
				addToChunk(core, chunk);
			}
		}

		private void unregister(BlockPos core) {
			var snapshot = snapshots.remove(core);
			dirty.remove(core);
			if (snapshot != null) {
				removeFromChunk(core, ChunkPos.containing(core));
				for (var chunk : snapshot.involvedChunks()) {
					removeFromChunk(core, chunk);
				}
			}
		}

		private void blockUpdated(BlockPos position) {
			for (var core : byChunk.getOrDefault(ChunkPos.containing(position), Set.of())) {
				if (core.equals(position) || snapshots.get(core).sampledPositions().contains(position)) {
					dirty.add(core);
				}
			}
		}

		private void chunkChanged(ChunkPos chunk) {
			dirty.addAll(byChunk.getOrDefault(chunk, Set.of()));
		}

		private void addToChunk(BlockPos core, ChunkPos chunk) {
			byChunk.computeIfAbsent(chunk, ignored -> new HashSet<>()).add(core);
		}

		private void removeFromChunk(BlockPos core, ChunkPos chunk) {
			var cores = byChunk.get(chunk);
			if (cores != null && cores.remove(core) && cores.isEmpty()) {
				byChunk.remove(chunk);
			}
		}
	}
}
