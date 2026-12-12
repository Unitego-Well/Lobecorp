package org.unitego.lobecorp.mixin.neoforge.damage;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

@Mixin(value = CommonHooks.class, remap = false)
public abstract class CommonHooksDamageMixin {
	@ModifyReturnValue(method = "onLivingDamagePre", at = @At("RETURN"))
	private static float lobecorp$combineHealth(float damage, LivingEntity entity, DamageContainer container) {
		return LcDamageUtil.afterDamagePre(entity, container, damage);
	}
}
