package org.unitego.lobecorp.api.damage;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

public interface ILcDamageContainer extends ILcDamageContextHolder {
	void lobecorp$setDamageContext(@Nullable LcDamageContext context);
}
