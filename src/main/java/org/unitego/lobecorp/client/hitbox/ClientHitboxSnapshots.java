package org.unitego.lobecorp.client.hitbox;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.world.hitbox.HitboxLevelData;
import org.unitego.lobecorp.world.hitbox.HitboxSnapshot;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Predicate;

/// 解析客户端判断框数据与动画绑定快照，仅供客户端调试渲染消费。
public class ClientHitboxSnapshots {
	/// 合并静态快照与符合筛选条件的动画绑定判断框快照。
	public static Collection<HitboxSnapshot> resolve(HitboxLevelData data, float partialTick,
	                                                 Predicate<HitboxBindingPayload> filter) {
		var result = new ArrayList<>(data.clientSnapshots());
		for (var binding : data.clientBindings()) {
			if (!filter.test(binding)) {
				continue;
			}

			var snapshot = resolveBinding(data, binding, partialTick);
			if (snapshot != null) {
				result.add(snapshot);
			}
		}

		return result;
	}

	private static @Nullable HitboxSnapshot resolveBinding(HitboxLevelData data, HitboxBindingPayload binding,
	                                                       float partialTick) {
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
				binding.purpose(), data.isClientActive(binding.id()), 0, null);
	}
}
