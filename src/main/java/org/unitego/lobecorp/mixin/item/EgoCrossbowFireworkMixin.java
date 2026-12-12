package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.component.FireworkExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

import java.util.List;

@Mixin(FireworkRocketEntity.class)
public class EgoCrossbowFireworkMixin {
	@SuppressWarnings("LocalMayUseName")
	@WrapOperation(method = "dealExplosionDamage", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean lobecorp$applyShotDamage(LivingEntity target, ServerLevel level, DamageSource source, float damage,
	                                         Operation<Boolean> original, @Local List<FireworkExplosion> explosions) {
		var rocket = (FireworkRocketEntity) (Object) this;
		var shotDamage = rocket.getExistingDataOrNull(LcAttachmentTypes.EGO_CROSSBOW_DAMAGE);
		return original.call(target, level, source, shotDamage == null ? damage : shotDamage * (damage / (5.0F + 2 * explosions.size())));
	}
}
