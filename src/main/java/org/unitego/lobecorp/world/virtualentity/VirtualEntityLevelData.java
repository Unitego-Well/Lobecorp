package org.unitego.lobecorp.world.virtualentity;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VirtualEntityLevelData {
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> entities = new Long2ObjectLinkedOpenHashMap<>();
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> mirrors = new Long2ObjectLinkedOpenHashMap<>();
	private final Map<ServerPlayer, Long2ObjectOpenHashMap<Observation>> observers = new IdentityHashMap<>();
	private final Map<IVirtualEntityHost, Set<VirtualEntity>> hosts = new HashMap<>();
	private final Long2ObjectOpenHashMap<Set<VirtualEntity>> chunks = new Long2ObjectOpenHashMap<>();
	private final Map<VirtualEntity, Long> indexedChunks = new IdentityHashMap<>();
	private final Set<IVirtualEntityHost> unloading = new HashSet<>();
	private final LongOpenHashSet unloadingChunks = new LongOpenHashSet();
	private long nextId = 1;
	private long nextEvent = 1;
	private long lastEvent;
	private long lastStateTick = Long.MIN_VALUE;
	private long clockOffset = Long.MAX_VALUE;
	private boolean ticking;
	private boolean closing;
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> pending = new Long2ObjectLinkedOpenHashMap<>();

	public long allocateEvent() {
		return nextEvent++;
	}

	public boolean acceptState(long serverTick, long localTick) {
		if (serverTick < lastStateTick) {
			return false;
		}
		lastStateTick = serverTick;
		clockOffset = Math.min(clockOffset, localTick - serverTick);
		return true;
	}

	public long localTime(long serverTime) {
		return serverTime + clockOffset;
	}

	public boolean acceptEvent(long sequence) {
		if (sequence <= lastEvent) {
			return false;
		}
		lastEvent = sequence;
		return true;
	}

	public long allocate() {
		return nextId++;
	}

	public Long2ObjectLinkedOpenHashMap<VirtualEntity> entities() {
		return entities;
	}

	public Long2ObjectLinkedOpenHashMap<VirtualEntity> mirrors() {
		return mirrors;
	}

	public Map<ServerPlayer, Long2ObjectOpenHashMap<Observation>> observers() {
		return observers;
	}

	public void add(VirtualEntity entity) {
		if (!accepts(entity)) {
			entity.remove();
			return;
		}

		(ticking ? pending : entities).put(entity.id(), entity);
		index(entity);
	}

	public boolean accepts(VirtualEntity entity) {
		var chunk = entity.host().chunk(entity);
		return !closing && !entity.isRemoved() && !unloading.contains(entity.host())
				&& (chunk == null || !unloadingChunks.contains(chunk.pack()))
				&& entity.host().isAvailable(entity);
	}

	public VirtualEntity find(long id, boolean mirror) {
		return mirror ? mirrors.get(id) : entities.containsKey(id) ? entities.get(id) : pending.get(id);
	}

	public List<VirtualEntity> all() {
		var result = new ArrayList<>(entities.values());
		result.addAll(pending.values());
		result.addAll(mirrors.values());
		return result;
	}

	public List<VirtualEntity> forHost(IVirtualEntityHost host) {
		return List.copyOf(hosts.getOrDefault(host, Set.of()));
	}

	public void index(VirtualEntity entity) {
		hosts.computeIfAbsent(entity.host(), _ -> new HashSet<>()).add(entity);
		updateChunk(entity);
	}

	public void unindex(VirtualEntity entity) {
		var owned = hosts.get(entity.host());
		if (owned != null) {
			owned.remove(entity);
			if (owned.isEmpty()) {
				hosts.remove(entity.host());
			}
		}

		var previous = indexedChunks.remove(entity);
		if (previous != null) {
			var bucket = chunks.get(previous.longValue());
			if (bucket != null) {
				bucket.remove(entity);
				if (bucket.isEmpty()) {
					chunks.remove(previous.longValue());
				}
			}
		}
	}

	public void updateChunk(VirtualEntity entity) {
		if (entity.isMirror() || entity.isRemoved()) {
			return;
		}

		var chunk = entity.host().chunk(entity);
		if (chunk == null) {
			return;
		}

		long key = chunk.pack();
		var previous = indexedChunks.put(entity, key);
		if (previous != null && previous == key) {
			return;
		}

		if (previous != null) {
			var bucket = chunks.get(previous.longValue());
			if (bucket != null) {
				bucket.remove(entity);
				if (bucket.isEmpty()) {
					chunks.remove(previous.longValue());
				}
			}
		}
		chunks.computeIfAbsent(key, _ -> new HashSet<>()).add(entity);
	}

	public void removeHost(IVirtualEntityHost host) {
		if (!unloading.add(host)) {
			return;
		}

		try {
			var owned = hosts.get(host);
			if (owned != null) {
				List.copyOf(owned).forEach(VirtualEntity::remove);
			}
		} finally {
			unloading.remove(host);
		}
	}

	public void removeChunk(ChunkPos chunk) {
		long key = chunk.pack();
		if (!unloadingChunks.add(key)) {
			return;
		}

		try {
			var owned = chunks.get(key);
			if (owned != null) {
				List.copyOf(owned).forEach(VirtualEntity::remove);
			}
		} finally {
			unloadingChunks.remove(key);
		}
	}

	public void removeUnloadedChunks(Level level) {
		for (long key : chunks.keySet().toLongArray()) {
			var chunk = ChunkPos.unpack(key);
			if (!level.hasChunk(chunk.x(), chunk.z())) {
				removeChunk(chunk);
			}
		}
	}

	public void clear() {
		closing = true;
		all().forEach(VirtualEntity::remove);
		entities.clear();
		pending.clear();
		mirrors.clear();
		hosts.clear();
		chunks.clear();
		indexedChunks.clear();
		observers.clear();
	}

	public void beginTick() {
		ticking = true;
	}

	public void endTick() {
		ticking = false;
		pending.values().removeIf(VirtualEntity::isRemoved);
		entities.putAll(pending);
		pending.clear();
	}

	public record Observation(long revision, long stateRevision, long appearanceRevision) {
	}
}
