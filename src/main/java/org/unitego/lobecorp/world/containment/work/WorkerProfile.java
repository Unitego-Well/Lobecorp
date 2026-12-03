package org.unitego.lobecorp.world.containment.work;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;

public interface WorkerProfile {
	LivingEntity workerEntity();

	default int duration() {
		var entity = workerEntity();
		double speed = entity.getAttributeValue(LcAttributes.WORK_SPEED) + WorkCurios.speed(entity);
		return Mth.clamp((int) Math.round(280 * (1 - speed / 100)), 200, 360);
	}

	default double chance(WorkType type, ResourceKey<AbnormalityDefinition> species, AbnormalityDefinition definition) {
		var entity = workerEntity();
		double points = entity.getAttributeValue(LcAttributes.WORK_SUCCESS_RATE)
				+ WorkCurios.success(entity, type, species);
		return Mth.clamp(definition.workPreferences().baseChance(type) + points / 100, 0, 1);
	}

	default void grow(WorkType type, DangerLevel danger, int positive, int processed, int total) {
		if (processed == 0) {
			return;
		}

		double limit = switch (danger) {
			case ZAYIN -> 30;
			case TETH -> 45;
			case HE -> 65;
			case WAW -> 85;
			case ALEPH -> 101;
		};
		var entity = workerEntity();
		double remaining = limit - Virtues.basePoints(entity, type.virtue());
		if (remaining > 0) {
			double performance = (processed + positive) / (2.0 * total);
			double delta = danger.getLevelValue() * performance * remaining / limit;
			Virtues.addBasePoints(entity, type.virtue(), Math.min(remaining, delta));
		}
	}
}
