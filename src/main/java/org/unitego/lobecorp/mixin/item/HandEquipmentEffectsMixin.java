package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemHands;

import java.util.Map;
import java.util.function.BiConsumer;

@Mixin(LivingEntity.class)
public class HandEquipmentEffectsMixin {
	@Unique
	private boolean lobecorp$offhandWasBlocked;

	@SuppressWarnings("LocalMayUseName")
	@WrapOperation(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;equipmentHasChanged(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean lobecorp$detectOffhandEffectChange(LivingEntity owner, ItemStack previous, ItemStack current,
	                                                   Operation<Boolean> original, @Local EquipmentSlot slot,
	                                                   @Share("offhandEffectsOnly") LocalBooleanRef effectsOnly) {
		boolean changed = original.call(owner, previous, current);
		if (slot != EquipmentSlot.OFFHAND) {
			return changed;
		}

		boolean changedEffects = !changed && !current.isEmpty() && lobecorp$offhandWasBlocked != ItemHands.isOffhandBlocked(owner);
		effectsOnly.set(changedEffects);
		return changed || changedEffects;
	}

	@WrapOperation(method = "collectEquipmentChanges", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"))
	private Event lobecorp$publishEffectiveEquipmentChange(IEventBus bus, Event event, Operation<Event> original) {
		if (!(event instanceof LivingEquipmentChangeEvent change) || change.getSlot() != EquipmentSlot.OFFHAND) {
			return original.call(bus, event);
		}

		var owner = change.getEntity();
		boolean blocked = ItemHands.isOffhandBlocked(owner);
		if (!lobecorp$offhandWasBlocked && !blocked) {
			return original.call(bus, event);
		}

		var previous = lobecorp$offhandWasBlocked ? ItemStack.EMPTY : change.getFrom();
		var current = blocked ? ItemStack.EMPTY : change.getTo();
		return owner.equipmentHasChanged(previous, current)
				? original.call(bus, new LivingEquipmentChangeEvent(owner, change.getSlot(), previous, current)) : event;
	}

	@WrapWithCondition(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;)V"))
	private boolean lobecorp$removePreviouslyActiveEffects(LivingEntity owner, ItemStack previous, EquipmentSlot inSlot,
	                                                       AttributeMap attributes) {
		return inSlot != EquipmentSlot.OFFHAND || !lobecorp$offhandWasBlocked;
	}

	@WrapWithCondition(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"))
	private boolean lobecorp$applyActiveModifiers(ItemStack stack, EquipmentSlot slot,
	                                              BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
		return ItemHands.isSlotActive((LivingEntity) (Object) this, slot);
	}

	@WrapWithCondition(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;runLocationChangedEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
	private boolean lobecorp$applyActiveLocationEffects(ServerLevel serverLevel, ItemStack stack, LivingEntity entity, EquipmentSlot slot) {
		return ItemHands.isSlotActive(entity, slot);
	}

	@Inject(method = "collectEquipmentChanges", at = @At("RETURN"))
	private void lobecorp$rememberOffhandEffectState(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> callback,
	                                                 @Share("offhandEffectsOnly") LocalBooleanRef effectsOnly) {
		lobecorp$offhandWasBlocked = ItemHands.isOffhandBlocked((LivingEntity) (Object) this);
		var changes = callback.getReturnValue();
		if (effectsOnly.get() && changes != null) {
			changes.remove(EquipmentSlot.OFFHAND);
		}
	}
}
