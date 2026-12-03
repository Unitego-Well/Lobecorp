package org.unitego.lobecorp.world.hitbox;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.tc.HitboxCreatePayload;
import org.unitego.lobecorp.network.tc.HitboxRemovePayload;
import org.unitego.lobecorp.network.tc.HitboxUpdatePayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

import java.util.ArrayList;
import java.util.List;

/// Level 判断框实例的创建、命中处理、同步和移除入口。
public final class HitboxManager {
	/// 单次当前 tick 生命周期。
	public static final int CURRENT_TICK_DURATION = 1;
	/// 无来源固定判断框的客户端同步半径。
	private static final double FIXED_HITBOX_SYNC_RANGE = 64.0;

	private HitboxManager() {
	}

	/// 创建非激活实例。首次推进时同步调用方已配置的来源、几何与动画绑定。
	///
	/// @param template      共享模板
	/// @param level         所在服务端维度
	/// @param position      初始中心
	/// @param durationTicks 包括预览在内的总寿命
	/// @return 已加入 Level 管理器的实例
	public static HitboxInstance create(HitboxTemplate template, ServerLevel level, Vec3 position,
	                                    int durationTicks) {
		var instance = new HitboxInstance(template, level, position, durationTicks);
		level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).add(instance);
		return instance;
	}

	/// 创建并绑定到一次技能运行实例的判断框。
	public static HitboxInstance create(HitboxTemplate template, ServerLevel level, Vec3 position,
	                                    int durationTicks, EntitySkillRuntime<?> runtime) {
		HitboxInstance instance = create(template, level, position, durationTicks);
		instance.bindToSkillRuntime(runtime);
		return instance;
	}

	/// 移除指定技能运行实例仍持有的全部判断框。
	public static void removeForSkillRuntime(EntitySkillRuntime<?> runtime) {
		if (!(runtime.owner().level() instanceof ServerLevel level)) {
			return;
		}

		List.copyOf(level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).instances()).stream()
				.filter(instance -> instance.skillRuntime() == runtime)
				.forEach(instance -> remove(level, instance.id()));
	}

	/// 按编号读取服务端 Level 中的实例。
	///
	/// @param level 所在服务端维度
	/// @param id    Level 内实例编号
	/// @return 当前实例；不存在时返回 `null`
	@Nullable
	public static HitboxInstance get(ServerLevel level, int id) {
		return level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).get(id);
	}

	/// 立即移除实例并向当前观察者发送移除载荷。
	///
	/// @param level 所在服务端维度
	/// @param id    Level 内实例编号
	/// @return 是否确实移除了实例
	public static boolean remove(ServerLevel level, int id) {
		HitboxInstance instance = level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).remove(id);
		if (instance == null) {
			return false;
		}

		instance.markRemoved();
		if (instance.isPublished()) {
			var removal = new HitboxRemovePayload(level.dimension(), id);
			var source = instance.source();
			if (source != null && (source.level() != level || source.isRemoved())) {
				PacketDistributor.sendToPlayersInDimension(level, removal);
			} else {
				send(instance, removal);
			}
		}

		return true;
	}

	/// 在 Level Tick Post 更新该维度的全部服务端实例。
	///
	/// @param level 当前服务端维度
	public static void tick(ServerLevel level) {
		HitboxLevelData data = level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA);
		List<HitboxInstance> instances = new ArrayList<>(data.instances());
		for (HitboxInstance instance : instances) {
			if (instance.isExpired()) {
				remove(level, instance.id());
				continue;
			}

			if (instance.hasInvalidSource()) {
				remove(level, instance.id());
				continue;
			}

			instance.updateFollowTransform();
			boolean active = instance.isActive() && !instance.isExhausted() && !instance.reachedTotalMaximum();
			boolean changed = instance.updatePublishedActive(active);
			if (instance.isActive() && !instance.isExhausted()) {
				processHits(instance);
			}
			instance.captureSweepHistory();

			if (instance.isRemoved()) {
				continue;
			}

			var binding = instance.clientBinding();
			if (!instance.isPublished()) {
				var create = new HitboxCreatePayload(level.dimension(), HitboxSnapshot.of(instance, active));
				if (binding == null) {
					send(instance, create);
				} else {
					send(instance, create, binding);
				}

				instance.markPublished();
			} else if (binding == null || changed) {
				send(instance, new HitboxUpdatePayload(level.dimension(), HitboxSnapshot.of(instance, active)));
			}
			instance.advanceLifetime();
		}
	}

	static void processHits(HitboxInstance instance) {
		if (instance.reachedTotalMaximum()) {
			handleExhausted(instance);
			return;
		}

		var query = new HitboxQuery(instance);
		for (Entity target : query.candidates()) {
			var contact = query.contact(target);
			if (contact == null || !contact.apply()) {
				continue;
			}

			instance.recordSuccess(target, instance.level().getGameTime());
			if (instance.reachedTotalMaximum()) {
				handleExhausted(instance);
				return;
			}
		}
	}

	private static void handleExhausted(HitboxInstance instance) {
		instance.exhaust();
		if (instance.source() == null) {
			instance.setRemainingTicks(1);
		}
	}

	public static void send(HitboxInstance instance,
	                        CustomPacketPayload payload, CustomPacketPayload... additional) {
		Entity source = instance.source();
		if (source != null) {
			if (source.level() == instance.level()) {
				PacketDistributor.sendToPlayersTrackingEntityAndSelf(source, payload, additional);
			}

			return;
		}

		Vec3 position = instance.position();
		PacketDistributor.sendToPlayersNear(instance.level(), null, position.x, position.y, position.z,
				FIXED_HITBOX_SYNC_RANGE, payload, additional);
	}
}
