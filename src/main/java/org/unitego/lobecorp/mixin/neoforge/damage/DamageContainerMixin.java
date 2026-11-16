package org.unitego.lobecorp.mixin.neoforge.damage;

import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

@Mixin(value = DamageContainer.class, remap = false)
public abstract class DamageContainerMixin implements ILcDamageContainer {
	@Unique
	private @Nullable LcDamageContext lobecorp$damageContext;

	@Override
	public @Nullable LcDamageContext lobecorp$getDamageContext() {
		return lobecorp$damageContext;
	}

	@Override
	public void lobecorp$setDamageContext(@Nullable LcDamageContext context) {
		lobecorp$damageContext = context;
	}
}
