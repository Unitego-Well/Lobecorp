package org.unitego.lobecorp.world.entity.state;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EntityStateAttachment {
	private final Map<Identifier, EntityStateStack<?>> stacks = new LinkedHashMap<>();
	private @Nullable Map<Identifier, Integer> tagReferences;
	private long revision;
	private boolean dirty;

	boolean hasTag(Identifier key) {
		return tagReferences != null && tagReferences.containsKey(key);
	}

	void retainTag(Identifier key) {
		if (tagReferences == null) {
			tagReferences = new HashMap<>();
		}

		tagReferences.merge(key, 1, Math::addExact);
	}

	void releaseTag(Identifier key) {
		if (tagReferences == null) {
			return;
		}

		tagReferences.computeIfPresent(key, (id, count) -> count == 1 ? null : count - 1);
		if (tagReferences.isEmpty()) {
			tagReferences = null;
		}
	}

	@SuppressWarnings("unchecked")
	public <T> EntityStateStack<T> stack(EntityStateType<T> type) {
		return (EntityStateStack<T>) stacks.get(type.id());
	}

	public <T> EntityStateStack<T> getOrCreate(EntityStateType<T> type) {
		var current = stack(type);
		if (current == null) {
			current = new EntityStateStack<>(type);
			stacks.put(type.id(), current);
		}
		return current;
	}

	public @Nullable EntityStateStack<?> stack(Identifier id) {
		return stacks.get(id);
	}

	public void remove(Identifier id) {
		stacks.remove(id);
		bump();
	}

	public long bump() {
		dirty = true;
		return ++revision;
	}

	public boolean takeDirty() {
		boolean result = dirty;
		dirty = false;
		return result;
	}

	public long revision() {
		return revision;
	}

	public Map<Identifier, EntityStateStack<?>> stacks() {
		return Collections.unmodifiableMap(stacks);
	}

	public boolean isEmpty() {
		return stacks.isEmpty();
	}

	public void beginSnapshot(long revision) {
		stacks.clear();
		this.revision = revision;
	}
}
