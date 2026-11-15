package org.unitego.lobecorp.world.hitbox;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/// 单个服务端或客户端 Level 的非持久判断框数据。
public class HitboxLevelData {
	private final Map<Integer, HitboxInstance> instances = new LinkedHashMap<>();
	private final Map<Integer, ClientEntry> clientEntries = new LinkedHashMap<>();
	private final Map<Integer, org.unitego.lobecorp.network.tc.HitboxBindingPayload> clientBindings = new LinkedHashMap<>();
	private int nextId = 1;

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

	/// 新建或覆盖客户端可见快照。
	///
	/// @param snapshot 最新服务端快照
	/// @param gameTime 客户端收到快照时的游戏时间
	public void upsertClient(HitboxSnapshot snapshot, long gameTime) {
		clientEntries.put(snapshot.id(), new ClientEntry(snapshot, gameTime));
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
		clientEntries.values().removeIf(entry -> entry.lastUpdateGameTime() < gameTime - 1);
	}

	/// @return 当前客户端调试渲染快照
	public Collection<HitboxSnapshot> clientSnapshots() {
		return clientSnapshots(0);
	}

	public Collection<HitboxSnapshot> clientSnapshots(float partialTick) {
		var result = new java.util.ArrayList<HitboxSnapshot>();
		clientEntries.values().stream()
				.filter(entry -> !clientBindings.containsKey(entry.snapshot().id()))
				.map(ClientEntry::snapshot).forEach(result::add);
		clientBindings.values().forEach(binding -> {
			var snapshot = resolve(binding, partialTick);
			if (snapshot != null) {
				result.add(snapshot);
			}
		});
		return result;
	}

	public void bindClient(org.unitego.lobecorp.network.tc.HitboxBindingPayload binding) {
		clientBindings.put(binding.id(), binding);
	}

	private static HitboxSnapshot resolve(org.unitego.lobecorp.network.tc.HitboxBindingPayload binding, float partialTick) {
		var snapshot = org.unitego.lobecorp.client.animation.LcClientAnimations.snapshot(binding.animationId());
		if (snapshot == null || snapshot.stopped()) {
			return null;
		}
		var skeleton = org.unitego.lobecorp.client.animation.LcClientAnimationResources.prepareContent(snapshot.content()).skeleton();
		var pose = org.unitego.lobecorp.client.animation.LcClientAnimations.authoritativePose(binding.animationId(), partialTick);
		if (skeleton == null || pose == null) {
			return null;
		}
		var anchor = binding.locator() == null
				? skeleton.boneTransform(pose, binding.bone(), snapshot.worldTransform())
				: skeleton.locatorTransform(pose, binding.bone(), binding.locator(), snapshot.worldTransform());
		var transform = anchor.compose(binding.offset());
		var angles = transform.rotation().getEulerAnglesZYX(new org.joml.Vector3f());
		double time = org.unitego.lobecorp.client.animation.LcClientAnimations.animationTime(binding.animationId(), partialTick);
		return new HitboxSnapshot(binding.id(), binding.size(), transform.position(),
				new net.minecraft.world.phys.Vec3(Math.toDegrees(angles.x), Math.toDegrees(angles.y),
						Math.toDegrees(angles.z)),
				binding.purpose(), time >= binding.startSeconds() && time < binding.endSeconds(), 0, null);
	}

	private record ClientEntry(HitboxSnapshot snapshot, long lastUpdateGameTime) {
	}
}
