package org.unitego.lobecorp.mixin.neoforge.damage;

import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

@Mixin(value = LivingIncomingDamageEvent.class, remap = false)
public abstract class LivingIncomingDamageEventMixin implements ILcDamageContextHolder {
	@Shadow
	public abstract DamageContainer getContainer();

	@Override
	public @Nullable LcDamageContext lobecorp$getDamageContext() {
		return ((ILcDamageContainer) getContainer()).lobecorp$getDamageContext();
	}
}
