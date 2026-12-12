package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.api.item.ItemHands;

@Mixin(EntityEquipment.class)
public class HandEquipmentTickMixin {
	@WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;inventoryTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
	private boolean lobecorp$tickActiveSlots(ItemStack stack, Level level, Entity owner, EquipmentSlot slot) {
		return !(owner instanceof LivingEntity living) || ItemHands.isSlotActive(living, slot);
	}
}
