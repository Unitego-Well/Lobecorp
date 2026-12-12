package org.unitego.lobecorp.client.photon.playback.section;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;

public final class SectionedEffectManager<K> {
	private final Map<K, SectionedEffectHandle> commands = new LinkedHashMap<>();
	private final Set<SectionedEffectHandle> tails = new LinkedHashSet<>();

	public boolean bind(K key, SectionedEffectHandle handle) {
		if (!handle.canAcceptCommands() || tails.contains(handle)) {
			return false;
		}
		var previous = commands.put(key, handle);
		if (previous != null && previous != handle) {
			retire(previous);
		}
		return true;
	}

	public @Nullable SectionedEffectHandle commandTarget(K key) {
		var handle = commands.get(key);
		return handle != null && handle.canAcceptCommands() ? handle : null;
	}

	public boolean requestExit(K key, SectionedEffectHandle expected) {
		if (!commands.remove(key, expected)) {
			return false;
		}
		retire(expected);
		return true;
	}

	public void tick() {
		var iterator = commands.values().iterator();
		while (iterator.hasNext()) {
			var handle = iterator.next();
			if (!handle.canAcceptCommands()) {
				iterator.remove();
				retainOrClose(handle);
			}
		}
		tails.removeIf(handle -> {
			if (handle.isTrackingTail()) {
				return false;
			}
			handle.forceClose();
			return true;
		});
	}

	public void forceCloseAll() {
		commands.values().forEach(SectionedEffectHandle::forceClose);
		tails.forEach(SectionedEffectHandle::forceClose);
		commands.clear();
		tails.clear();
	}

	private void retire(SectionedEffectHandle handle) {
		handle.requestExit();
		retainOrClose(handle);
	}

	private void retainOrClose(SectionedEffectHandle handle) {
		if (handle.isTrackingTail()) {
			tails.add(handle);
		} else {
			handle.forceClose();
		}
	}
}
