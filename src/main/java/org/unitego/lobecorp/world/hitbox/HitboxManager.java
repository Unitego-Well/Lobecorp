package org.unitego.lobecorp.world.hitbox;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

import java.util.ArrayList;
import java.util.List;

/// Level 判断框实例的创建、命中处理、同步和移除入口。
public final class HitboxManager {
	/// 单次当前 tick 生命周期。
	public static final int CURRENT_TICK_DURATION = 1;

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

	/// 立即移除服务端实例。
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

			boolean active = instance.prepareWindow();
			instance.updatePublishedActive(active);
			if (instance.isActive() && !instance.isExhausted()) {
				processHits(instance);
			}
			instance.captureSweepHistory();

			if (instance.isRemoved()) {
				continue;
			}

			instance.markPublished();
			instance.advanceLifetime();
		}

		HitboxDebugSync.tick(level);
	}

	static void processHits(HitboxInstance instance) {
		if (instance.reachedTotalMaximum()) {
			instance.finishHits();
			return;
		}

		var query = new HitboxQuery(instance);
		for (Entity target : query.candidates()) {
			var contact = query.contact(target);
			if (contact != null && instance.applyContactAndFinishIfExhausted(contact)) {
				return;
			}
		}
	}

}
