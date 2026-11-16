package org.unitego.lobecorp.api.damage;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

public interface ILcDamageContextHolder {
	@Nullable LcDamageContext lobecorp$getDamageContext();
}
