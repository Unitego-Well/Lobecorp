package org.unitego.lobecorp.api.damage.continuous;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.world.entity.damage.continuous.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ContinuousDamages {
	public static Builder builder(Holder<ContinuousDamageType> type, DamageSourceSpec source) {
		return new Builder(type, source);
	}

	public static void apply(LivingEntity target, Identifier key, DamageTypeStack stack) {
		ContinuousDamageUtil.apply(target, key, stack);
	}

	public static Map<Identifier, DamageTypeStack> snapshot(LivingEntity target) {
		return ContinuousDamageUtil.snapshot(target);
	}

	/// 客户端按接收后的实体tick预测剩余时间，不在客户端造成伤害或判定移除。
	public static Map<Identifier, DamageTypeStack> view(LivingEntity target) {
		var state = target.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state == null || !target.level().isClientSide()) {
			return snapshot(target);
		}

		int elapsed = Math.max(0, target.tickCount - state.syncedAtAge());
		var view = new LinkedHashMap<Identifier, DamageTypeStack>();
		state.snapshot().forEach((key, stack) -> view.put(key, stack.elapse(elapsed)));
		return Map.copyOf(view);
	}

	public static boolean remove(LivingEntity target, Identifier key) {
		return ContinuousDamageUtil.remove(target, key);
	}

	public static void clear(LivingEntity target) {
		ContinuousDamageUtil.clear(target);
	}

	public static void report(LivingEntity target, Holder<DamageActionType> action, String detail, int units) {
		ContinuousDamageUtil.report(target, action, detail, units);
	}

	public static class Builder {
		private final Holder<ContinuousDamageType> type;
		private final DamageSourceSpec source;
		private float damage;
		private int interval;
		private long ticks = -1;
		private int charges = -1;
		private TriggerBudget.Consumption consumption = TriggerBudget.Consumption.ATTEMPT;
		private TriggerSchedule.CooldownMode cooldown = TriggerSchedule.CooldownMode.SHARED;
		private List<TriggerRule> rules = List.of();

		private Builder(Holder<ContinuousDamageType> type, DamageSourceSpec source) {
			this.type = type;
			this.source = source;
			this.damage = type.value().defaultDamage();
			this.interval = type.value().defaultInterval();
		}

		public Builder damage(float amount) {
			damage = amount;
			return this;
		}

		public Builder interval(int ticks) {
			interval = ticks;
			return this;
		}

		public Builder duration(long ticks) {
			this.ticks = ticks;
			return this;
		}

		public Builder charges(int count, TriggerBudget.Consumption consumption) {
			charges = count;
			this.consumption = consumption;
			return this;
		}

		public Builder triggers(TriggerSchedule.CooldownMode cooldown, TriggerRule... rules) {
			this.cooldown = cooldown;
			this.rules = List.of(rules);
			return this;
		}

		public DamageTypeStack build() {
			return new DamageTypeStack(type, source, damage, new Lifetime(ticks), new TriggerBudget(charges, consumption),
					new TriggerSchedule(interval, cooldown, rules, 0, Map.of())).fresh();
		}
	}
}
