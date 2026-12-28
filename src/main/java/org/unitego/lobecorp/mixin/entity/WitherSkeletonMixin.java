package org.unitego.lobecorp.mixin.entity;

import org.unitego.containment.conductor.ConductorOrders;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WitherSkeleton.class)
public abstract class WitherSkeletonMixin {
	@Inject(method = "canHoldItem", at = @At("HEAD"), cancellable = true)
	private void lobecorp$allowConductorBow(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
		WitherSkeleton skeleton = (WitherSkeleton) (Object) this;
		if (stack.getItem() instanceof BowItem && ConductorOrders.isControlled(skeleton)) {
			callback.setReturnValue(true);
		}
	}
}
