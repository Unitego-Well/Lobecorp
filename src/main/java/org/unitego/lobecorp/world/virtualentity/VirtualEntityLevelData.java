package org.unitego.lobecorp.world.virtualentity;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VirtualEntityLevelData {
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> entities = new Long2ObjectLinkedOpenHashMap<>();
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> mirrors = new Long2ObjectLinkedOpenHashMap<>();
	private final Map<UUID, Long2LongOpenHashMap> observers = new HashMap<>();
	private long nextId = 1;
	private long nextEvent = 1;
	private long lastEvent;
	private boolean ticking;
	private final Long2ObjectLinkedOpenHashMap<VirtualEntity> pending = new Long2ObjectLinkedOpenHashMap<>();

	public long allocateEvent() {
		return nextEvent++;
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

	public Map<UUID, Long2LongOpenHashMap> observers() {
		return observers;
	}

	public void add(VirtualEntity entity) {
		(ticking ? pending : entities).put(entity.id(), entity);
	}

	public void beginTick() {
		ticking = true;
	}

	public void endTick() {
		ticking = false;
		entities.putAll(pending);
		pending.clear();
	}
}
