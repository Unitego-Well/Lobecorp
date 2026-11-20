package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

@Mixin(Player.class)
public abstract class PlayerMixin extends Avatar implements ContainerUser {
	protected PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;",
			at = @At("HEAD"), cancellable = true)
	private void lobecorp$blockDropping(ItemStack stack, boolean thrownFromHand,
	                                    CallbackInfoReturnable<ItemEntity> callback) {
		Player player = (Player) (Object) this;
		if (EntityStateTypes.BLOCK_ITEM_DROP.resolve(player)) {
			callback.setReturnValue(null);
		}
	}

	@WrapMethod(method = "actuallyHurt")
	private void lobecorp$applyDamageChannels(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
		LcDamageUtil.actuallyHurt((LivingEntity) (Object) this, level, source, dmg, original);
	}

	@WrapOperation(method = "attack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double lobecorp$useMainHandAttackDamage(Player player, Holder<Attribute> attribute, Operation<Double> original) {
		return player.getWeaponItem().getItem() instanceof IEgoWeapon
				? HandAttackAttributeUtil.damage(player, InteractionHand.MAIN_HAND) : original.call(player, attribute);
	}

	@WrapOperation(method = "getCurrentItemAttackStrengthDelay", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double lobecorp$useMainHandAttackSpeed(Player player, Holder<Attribute> attribute, Operation<Double> original) {
		return player.getMainHandItem().getItem() instanceof IEgoWeapon
				? HandAttackAttributeUtil.usableSpeed(player, InteractionHand.MAIN_HAND) : original.call(player, attribute);
	}

	@WrapOperation(method = "getProjectile", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$skipInactiveInventoryAmmo(Inventory inventory, int slot, Operation<ItemStack> original) {
		return slot == Inventory.SLOT_OFFHAND && ItemHands.isOffhandBlocked(inventory.player)
				? ItemStack.EMPTY : original.call(inventory, slot);
	}
}
