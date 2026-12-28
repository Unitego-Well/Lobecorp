package org.unitego.lobecorp.api.damage;

import org.jspecify.annotations.Nullable;
import org.unitego.egocurios.GiftEffects;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

public interface ILcDamageContextHolder extends GiftEffects.DamagePortion {
	@Nullable LcDamageContext lobecorp$getDamageContext();

	@Override
	default boolean resourceOnly() {
		var context = lobecorp$getDamageContext();
		return context != null && context.resourceOnly();
	}
}
