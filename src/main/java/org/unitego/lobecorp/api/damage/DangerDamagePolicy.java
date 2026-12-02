package org.unitego.lobecorp.api.damage;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;

@FunctionalInterface
public interface DangerDamagePolicy {
	DangerDamagePolicy NEUTRAL = (source, defender, channel, levelDifference) -> 1.0;

	double multiplier(DamageSource source, LivingEntity defender, LcDamageType channel, int levelDifference);
}
