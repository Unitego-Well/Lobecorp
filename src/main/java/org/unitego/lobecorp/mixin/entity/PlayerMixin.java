package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.damagesource.IScalingFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;

@Mixin(Player.class)
public abstract class PlayerMixin extends Avatar implements ContainerUser {
	@Unique
	private boolean lobecorp$offhandStab;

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

	@WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;setHealth(F)V"))
	private void lobecorp$measureCompensation(Player player, float health, Operation<Void> original) {
		LcDamageUtil.applyHealthDamage(player, health, original);
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/common/damagesource/IScalingFunction;scaleDamage(Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/player/Player;FLnet/minecraft/world/Difficulty;)F",
			remap = false))
	private float lobecorp$scaleWeaponDamageOnce(IScalingFunction scaling, DamageSource source, Player player,
	                                            float damage, Difficulty difficulty, Operation<Float> original) {
		return MultiDamageUtil.skipsDifficultyScaling(source) ? damage : original.call(scaling, source, player, damage, difficulty);
	}

	@WrapOperation(method = "attack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double lobecorp$useMainHandAttackDamage(Player player, Holder<Attribute> attribute, Operation<Double> original) {
		var damage = original.call(player, attribute);
		return attribute.equals(Attributes.ATTACK_DAMAGE)
				? damage + HandAttackAttributeUtil.damageBonus(player, InteractionHand.MAIN_HAND) : damage;
	}

	@WrapOperation(method = "getCurrentItemAttackStrengthDelay", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double lobecorp$useMainHandAttackSpeed(Player player, Holder<Attribute> attribute, Operation<Double> original) {
		var speed = original.call(player, attribute);
		var hand = lobecorp$offhandStab ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		var bonus = HandAttackAttributeUtil.speedBonus(player, hand);
		return bonus == 0.0 ? speed : Math.max(HandAttackAttributeUtil.MINIMUM_SPEED, speed + bonus);
	}

	@WrapMethod(method = "stabAttack")
	private boolean lobecorp$useStabbingHand(EquipmentSlot slot, Entity target, float baseDamage, boolean dealsDamage,
	                                        boolean dealsKnockback, boolean dismounts, Operation<Boolean> original) {
		if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
			return original.call(slot, target, baseDamage, dealsDamage, dealsKnockback, dismounts);
		}

		var previous = lobecorp$offhandStab;
		lobecorp$offhandStab = slot == EquipmentSlot.OFFHAND;
		var hand = lobecorp$offhandStab ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		try {
			var damage = (float) (baseDamage + HandAttackAttributeUtil.damageBonus(this, hand));
			return original.call(slot, target, damage, dealsDamage, dealsKnockback, dismounts);
		} finally {
			lobecorp$offhandStab = previous;
		}
	}

	@WrapOperation(method = "getProjectile", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack lobecorp$skipInactiveInventoryAmmo(Inventory inventory, int slot, Operation<ItemStack> original) {
		return slot == Inventory.SLOT_OFFHAND && ItemHands.isOffhandBlocked(inventory.player)
				? ItemStack.EMPTY : original.call(inventory, slot);
	}
}
