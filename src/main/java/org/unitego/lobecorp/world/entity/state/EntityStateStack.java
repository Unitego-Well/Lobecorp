package org.unitego.lobecorp.world.entity.state;

import java.util.*;

/// 按插入顺序保存同一状态的独立施加项；句柄可从中间移除。
public final class EntityStateStack<T> {
	private final EntityStateType<T> type;
	private final Map<UUID, T> entries = new LinkedHashMap<>();

	public EntityStateStack(EntityStateType<T> type) {
		this.type = type;
	}

	public EntityStateType<T> type() {
		return type;
	}

	public UUID push(T value) {
		var id = UUID.randomUUID();
		entries.put(id, value);
		return id;
	}

	public boolean update(UUID id, T value) {
		if (!entries.containsKey(id)) {
			return false;
		}
		entries.put(id, value);
		return true;
	}

	public boolean remove(UUID id) {
		return entries.remove(id) != null;
	}

	public List<T> values() {
		return Collections.unmodifiableList(new ArrayList<>(entries.values()));
	}

	public Map<UUID, T> entries() {
		return Collections.unmodifiableMap(entries);
	}

	@SuppressWarnings("unchecked")
	public void restore(UUID id, Object value) {
		entries.put(id, (T) value);
	}

	public boolean isEmpty() {
		return entries.isEmpty();
	}
}
