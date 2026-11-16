package org.unitego.lobecorp.mixin.neoforge.damage;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

@Mixin(value = LivingDamageEvent.Post.class, remap = false)
public abstract class LivingDamageEventPostMixin implements ILcDamageContextHolder {
	@Unique
	private @Nullable LcDamageContext lobecorp$damageContext;

	@Inject(method = "<init>(Lnet/minecraft/world/entity/LivingEntity;Lnet/neoforged/neoforge/common/damagesource/DamageContainer;)V", at = @At("RETURN"))
	private void lobecorp$captureDamageContext(LivingEntity entity, DamageContainer container, CallbackInfo callbackInfo) {
		lobecorp$damageContext = ((ILcDamageContainer) container).lobecorp$getDamageContext();
	}

	@Override
	public @Nullable LcDamageContext lobecorp$getDamageContext() {
		return lobecorp$damageContext;
	}
}
