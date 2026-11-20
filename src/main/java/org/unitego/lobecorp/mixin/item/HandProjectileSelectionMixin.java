package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(ProjectileWeaponItem.class)
public class HandProjectileSelectionMixin {
	@WrapOperation(method = "getHeldProjectile", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack lobecorp$selectActiveAmmo(LivingEntity owner, InteractionHand hand, Operation<ItemStack> original) {
		return ItemHands.canUse(owner, hand) ? original.call(owner, hand) : ItemStack.EMPTY;
	}
}
