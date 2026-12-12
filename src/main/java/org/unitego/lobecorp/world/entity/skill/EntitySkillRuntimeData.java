package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.Lobecorp;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/// 实体技能的非持久化运行态容器。
///
/// 运行实例只属于当前加载的实体；该附件不序列化、不跨世界迁移，也不保存持久化业务数据。
/// 生命周期由 [IEntitySkillAccess] 能力统一推进和清理。
public class EntitySkillRuntimeData {
	private static final int MAX_REQUESTS_PER_TICK = 64;
	private static final int MAX_EFFECTS_PER_TICK = 256;
	private final ArrayDeque<Runnable> effects = new ArrayDeque<>();
	private int budgetTick = Integer.MIN_VALUE;
	private int requests;
	private int effectCount;
	private boolean dispatching;
	private ItemStack nativeMeleeWeapon = ItemStack.EMPTY;
	private long nativeMeleeUntil;
	public List<EntitySkillRuntime<?>> active = new ArrayList<>();
	/// 各多段技能独立的续段状态；随当前实体卸载或运行态清理而丢弃。
	public Map<MultiStageSkill<?>, MultiStageSkill.Sequence> multiStageSequences = new HashMap<>();
	/// 当前实体内下一个运行实例 ID；仅用于本次加载期间的客户端同步关联。
	public long nextRuntimeId = 1L;
	public final Map<Long, EntitySkillRuntime<?>> predictions = new LinkedHashMap<>();

	public void beginNativeMeleeSwing(ItemStack weapon, long endsAt) {
		nativeMeleeWeapon = weapon;
		nativeMeleeUntil = endsAt;
	}

	public boolean hasNativeMeleeSwing(ItemStack weapon, long now) {
		if (now >= nativeMeleeUntil || weapon != nativeMeleeWeapon) {
			clearNativeMeleeSwing();
			return false;
		}
		return true;
	}

	public void clearNativeMeleeSwing() {
		nativeMeleeWeapon = ItemStack.EMPTY;
		nativeMeleeUntil = 0;
	}

	public void rememberPrediction(EntitySkillRuntime<?> runtime) {
		if (runtime.inputId() != 0) {
			predictions.put(runtime.inputId(), runtime);
			while (predictions.size() > 128) {
				predictions.remove(predictions.keySet().iterator().next());
			}
		}
	}

	public long allocateRuntimeId() {
		return nextRuntimeId++;
	}

	public EntitySkillRuntime<?> find(long runtimeId) {
		return active.stream().filter(runtime -> runtime.id() == runtimeId).findFirst().orElse(null);
	}

	public boolean acceptRequest(int tick) {
		refreshBudget(tick);
		return requests++ < MAX_REQUESTS_PER_TICK;
	}

	public void effect(int tick, Runnable effect) {
		refreshBudget(tick);
		if (effects.size() >= MAX_EFFECTS_PER_TICK || effectCount >= MAX_EFFECTS_PER_TICK) {
			return;
		}
		effects.add(effect);
		if (dispatching) {
			return;
		}
		dispatching = true;
		try {
			while (!effects.isEmpty() && effectCount++ < MAX_EFFECTS_PER_TICK) {
				effects.removeFirst().run();
			}
			if (!effects.isEmpty()) {
				effects.clear();
				Lobecorp.LOGGER.warn("Immediate skill effects reached the processing limit per entity per tick");
			}
		} finally {
			dispatching = false;
			effects.clear();
		}
	}

	private void refreshBudget(int tick) {
		if (budgetTick != tick) {
			budgetTick = tick;
			requests = 0;
			effectCount = 0;
		}
	}
}
