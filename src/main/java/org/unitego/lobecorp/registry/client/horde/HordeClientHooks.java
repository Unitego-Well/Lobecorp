package org.unitego.lobecorp.registry.client.horde;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/// 浪潮提供资源生命周期扩展点，不反向依赖具体玩法。
public class HordeClientHooks {
	private static final List<Hooks> hooks = new ArrayList<>();
	private static final List<Consumer<UUID>> removals = new ArrayList<>();

	public static void register(Runnable prepare, Runnable resourcesReleased, Runnable sessionClosed) {
		hooks.add(new Hooks(prepare, resourcesReleased, sessionClosed));
	}

	public static void onRemove(Consumer<UUID> listener) {
		removals.add(listener);
	}

	public static void removed(UUID instance) {
		removals.forEach(listener -> listener.accept(instance));
	}

	public static void prepare() {
		hooks.forEach(value -> value.prepare().run());
	}

	public static void releaseResources() {
		hooks.forEach(value -> value.resourcesReleased().run());
	}

	public static void closeSession() {
		hooks.forEach(value -> value.sessionClosed().run());
	}

	private record Hooks(Runnable prepare, Runnable resourcesReleased, Runnable sessionClosed) {
	}
}
