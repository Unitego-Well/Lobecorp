package org.unitego.lobecorp.world.hitbox;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// 单个服务端或客户端 Level 的非持久判断框数据。
public class HitboxLevelData {
	private final Map<Integer, HitboxInstance> instances = new LinkedHashMap<>();
	private final Map<Integer, ClientEntry> clientEntries = new LinkedHashMap<>();
	private final Map<Integer, HitboxBindingPayload> clientBindings = new LinkedHashMap<>();
	private int nextId = 1;
	private boolean clientDebugEnabled;
	private @Nullable Integer pendingDebugRequest;

	protected int add(HitboxInstance instance) {
		int id = nextId++;
		instance.setId(id);
		instances.put(id, instance);
		return id;
	}

	protected HitboxInstance get(int id) {
		return instances.get(id);
	}

	protected HitboxInstance remove(int id) {
		return instances.remove(id);
	}

	protected Collection<HitboxInstance> instances() {
		return instances.values();
	}

	public void awaitClientDebugReset(int requestId) {
		clearClientDebug();
		pendingDebugRequest = requestId;
	}

	public void acceptClientDebugReset(int requestId) {
		if (pendingDebugRequest != null && pendingDebugRequest == requestId) {
			clearClientDebug();
			clientDebugEnabled = true;
		}
	}

	public void clearClientDebug() {
		pendingDebugRequest = null;
		clientDebugEnabled = false;
		clientEntries.clear();
		clientBindings.clear();
	}

	/// 新建或覆盖客户端可见快照。
	///
	/// @param snapshot 最新服务端快照
	/// @param gameTime 客户端收到快照时的游戏时间
	public void upsertClient(HitboxSnapshot snapshot, long gameTime) {
		if (clientDebugEnabled) {
			clientEntries.put(snapshot.id(), new ClientEntry(snapshot, gameTime));
		}
	}

	/// 移除客户端可见实例。
	///
	/// @param id Level 内实例编号
	public void removeClient(int id) {
		clientEntries.remove(id);
		clientBindings.remove(id);
	}

	/// 清除不再被服务端更新的客户端镜像，防止离开跟踪范围后残留。
	///
	/// @param gameTime 当前客户端游戏时间
	public void pruneClient(long gameTime) {
		clientEntries.values().removeIf(entry -> !clientBindings.containsKey(entry.snapshot().id())
				&& entry.lastUpdateGameTime() < gameTime - 1);
	}

	/// @return 当前未绑定动画的客户端调试渲染快照
	public Collection<HitboxSnapshot> clientSnapshots() {
		return clientEntries.values().stream()
				.filter(entry -> !clientBindings.containsKey(entry.snapshot().id()))
				.map(ClientEntry::snapshot)
				.toList();
	}

	public void bindClient(HitboxBindingPayload binding) {
		if (clientDebugEnabled) {
			clientBindings.put(binding.id(), binding);
		}
	}

	public Collection<HitboxBindingPayload> clientBindings() {
		return List.copyOf(clientBindings.values());
	}

	public List<HitboxBindingPayload> clientBindings(UUID animationId) {
		return clientBindings.values().stream().filter(binding -> binding.animationId().equals(animationId)).toList();
	}

	public boolean isClientActive(int id) {
		var entry = clientEntries.get(id);
		return entry != null && entry.snapshot().active();
	}

	private record ClientEntry(HitboxSnapshot snapshot, long lastUpdateGameTime) {
	}
}
