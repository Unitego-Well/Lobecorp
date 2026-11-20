package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(TemptGoal.class)
public class HandTemptGoalMixin {
	@WrapOperation(method = "shouldFollow", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$skipInactiveLure(LivingEntity owner, Operation<ItemStack> original) {
		return ItemHands.isOffhandBlocked(owner) ? ItemStack.EMPTY : original.call(owner);
	}
}
