package org.unitego.lobecorp.mixin.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoCrossbowItem;

@Mixin(CrossbowItem.class)
public class HandCrossbowMixin {
	@Inject(method = "performShooting", at = @At("HEAD"), cancellable = true)
	private void lobecorp$preventInactiveCrossbowShot(Level level, LivingEntity shooter, InteractionHand hand,
	                                                  ItemStack weapon, float power, float uncertainty,
	                                                  @Nullable LivingEntity targetOverride, CallbackInfo callback) {
		if (!ItemHands.canUse(shooter, hand)) {
			callback.cancel();
		}
	}

	@Inject(method = "getChargeDuration", at = @At("RETURN"), cancellable = true)
	private static void lobecorp$applyAttackSpeed(ItemStack crossbow, LivingEntity user, CallbackInfoReturnable<Integer> callback) {
		if (crossbow.getItem() instanceof EgoCrossbowItem weapon) {
			double rate = weapon.cadence().animationRate(user, InteractionHand.MAIN_HAND);
			callback.setReturnValue(Math.max(1, (int) Math.ceil(callback.getReturnValue() / rate)));
		}
	}
}
