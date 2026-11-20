package org.unitego.lobecorp.world.hitbox;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/// 单个服务端或客户端 Level 的非持久判断框数据。
public class HitboxLevelData {
	private final Map<Integer, HitboxInstance> instances = new LinkedHashMap<>();
	private final Map<Integer, ClientEntry> clientEntries = new LinkedHashMap<>();
	private final Map<Integer, HitboxBindingPayload> clientBindings = new LinkedHashMap<>();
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
		clientEntries.values().removeIf(entry -> !clientBindings.containsKey(entry.snapshot().id())
				&& entry.lastUpdateGameTime() < gameTime - 1);
	}

	/// @return 当前客户端调试渲染快照
	public Collection<HitboxSnapshot> clientSnapshots() {
		return clientSnapshots(0);
	}

	public Collection<HitboxSnapshot> clientSnapshots(float partialTick) {
		return clientSnapshots(partialTick, binding -> true);
	}

	public Collection<HitboxSnapshot> clientSnapshots(float partialTick, Predicate<HitboxBindingPayload> filter) {
		var result = new ArrayList<HitboxSnapshot>();
		clientEntries.values().stream()
				.filter(entry -> !clientBindings.containsKey(entry.snapshot().id()))
				.map(ClientEntry::snapshot).forEach(result::add);
		clientBindings.values().forEach(binding -> {
			if (!filter.test(binding)) {
				return;
			}
			var snapshot = resolve(binding, partialTick);
			if (snapshot != null) {
				result.add(snapshot);
			}
		});
		return result;
	}

	public void bindClient(HitboxBindingPayload binding) {
		clientBindings.put(binding.id(), binding);
	}

	public List<HitboxBindingPayload> clientBindings(UUID animationId) {
		return clientBindings.values().stream().filter(binding -> binding.animationId().equals(animationId)).toList();
	}

	public boolean isClientActive(int id) {
		var entry = clientEntries.get(id);
		return entry != null && entry.snapshot().active();
	}

	private HitboxSnapshot resolve(HitboxBindingPayload binding, float partialTick) {
		var snapshot = LcClientAnimations.snapshot(binding.animationId());
		if (snapshot == null || snapshot.stopped()) {
			return null;
		}
		var skeleton = LcGeckoResources.skeleton(snapshot.content());
		var bone = skeleton.bones().get(binding.bone());
		if (bone == null || binding.locator() != null && !bone.locators().containsKey(binding.locator())) {
			return null;
		}

		var pose = LcClientAnimations.visualPose(binding.animationId(), partialTick);
		var root = LcClientAnimations.worldTransform(binding.animationId(), partialTick);
		if (pose == null || root == null) {
			return null;
		}

		var anchor = skeleton.anchorMatrix(pose, binding.bone(), binding.locator(), root);
		anchor.mul(binding.offset().matrix());
		var transform = LcTransform.fromMatrix(anchor);
		var angles = transform.rotation().getEulerAnglesZYX(new Vector3f());
		var size = binding.size();
		if (binding.scaleWithBone() && size instanceof BoxSize base) {
			size = base.enclosing(anchor, transform.rotation());
			if (size == null) {
				return null;
			}
		}
		return new HitboxSnapshot(binding.id(), size, transform.position(),
				new Vec3(Math.toDegrees(angles.x), Math.toDegrees(angles.y),
						Math.toDegrees(angles.z)),
				binding.purpose(), isClientActive(binding.id()), 0, null);
	}

	private record ClientEntry(HitboxSnapshot snapshot, long lastUpdateGameTime) {
	}
}
