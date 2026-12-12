package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.LcRegistries;

/// 不可变运行实例；调用方通过公共API替换，不能绕过附件标脏修改内部状态。
public record DamageTypeStack(Holder<ContinuousDamageType> type, DamageSourceSpec damageSource,
                              float damagePerTrigger, Lifetime lifetime, TriggerBudget budget,
                              TriggerSchedule schedule) {
	public static final Codec<DamageTypeStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			LcRegistries.CONTINUOUS_DAMAGE_TYPE.holderByNameCodec().fieldOf("type").forGetter(DamageTypeStack::type),
			DamageSourceSpec.CODEC.fieldOf("damage_source").forGetter(DamageTypeStack::damageSource),
			Codec.floatRange(0, Float.MAX_VALUE).fieldOf("damage").forGetter(DamageTypeStack::damagePerTrigger),
			Lifetime.CODEC.fieldOf("lifetime").forGetter(DamageTypeStack::lifetime),
			TriggerBudget.CODEC.fieldOf("budget").forGetter(DamageTypeStack::budget),
			TriggerSchedule.CODEC.fieldOf("schedule").forGetter(DamageTypeStack::schedule)
	).apply(instance, DamageTypeStack::new));

	public DamageTypeStack {
		if (!Float.isFinite(damagePerTrigger) || damagePerTrigger < 0) {
			damagePerTrigger = 0;
		}
	}

	public DamageTypeStack fresh() {
		return new DamageTypeStack(type, damageSource, damagePerTrigger, lifetime, budget, schedule.fresh(type.value().periodic()));
	}

	public DamageTypeStack advance() {
		return elapse(1);
	}

	public DamageTypeStack elapse(int ticks) {
		int elapsed = Math.max(0, ticks);
		long remaining = lifetime.remainingTicks();
		long nextRemaining = remaining < 0 ? remaining : Math.max(0, remaining - elapsed);
		var nextSchedule = schedule.elapse(elapsed);
		if (nextRemaining == remaining && nextSchedule == schedule) {
			return this;
		}

		return new DamageTypeStack(type, damageSource, damagePerTrigger,
				new Lifetime(nextRemaining), budget, nextSchedule);
	}

	public DamageTypeStack triggered(Identifier action, int cost, boolean damageSucceeded) {
		int remaining = budget.remaining();
		if (remaining >= 0 && (budget.consumption() == TriggerBudget.Consumption.ATTEMPT || damageSucceeded)) {
			remaining = Math.max(0, remaining - cost);
		}

		return new DamageTypeStack(type, damageSource, damagePerTrigger, lifetime,
				new TriggerBudget(remaining, budget.consumption()), schedule.triggered(action, type.value().periodic()));
	}
}
