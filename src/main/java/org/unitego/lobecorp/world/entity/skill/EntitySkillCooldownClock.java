package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class EntitySkillCooldownClock {
	private static final long UNINITIALIZED_TICK = -1L;
	private final Map<Identifier, Double> fractions = new HashMap<>();
	private long lastTick = UNINITIALIZED_TICK;

	public EntitySkillCooldownClock() {
	}

	public Map<Identifier, Long> advance(Map<Identifier, Long> cooldowns, long now, double speed) {
		if (now == lastTick) {
			return cooldowns;
		}

		Map<Identifier, Long> next = new LinkedHashMap<>(cooldowns);
		for (var entry : cooldowns.entrySet()) {
			Identifier skill = entry.getKey();
			if (entry.getValue() <= 0) {
				fractions.remove(skill);
				next.remove(skill);
				continue;
			}

			double remaining = entry.getValue() + fractions.getOrDefault(skill, 0.0)
					- Math.max(0, speed);
			long rounded = (long) Math.ceil(Math.max(0.0, remaining));
			if (rounded > 0) {
				next.put(skill, rounded);
			} else {
				next.remove(skill);
			}
			if (rounded == 0L) {
				fractions.remove(skill);
			} else {
				fractions.put(skill, remaining - rounded);
			}
		}

		fractions.keySet().retainAll(cooldowns.keySet());
		lastTick = now;
		return next.equals(cooldowns) ? cooldowns : Map.copyOf(next);
	}

	/// 重新设置某技能冷却时，仅清除该技能的旧小数进度。
	public void reset(Identifier skill) {
		fractions.remove(skill);
	}
}
