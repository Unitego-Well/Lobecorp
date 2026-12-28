package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.seedoflight.api.control.Stun;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity implements Targeting, EquipmentUser, Leashable {
	protected MobMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@WrapOperation(method = "doHurtTarget", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Mob;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double lobecorp$useMainHandAttackDamage(Mob mob, Holder<Attribute> attribute, Operation<Double> original) {
		return IEgoWeapon.provider(mob.getWeaponItem().getItem()) instanceof IEgoWeapon
				? HandAttackAttributeUtil.damage(mob, InteractionHand.MAIN_HAND) : original.call(mob, attribute);
	}

	@WrapOperation(method = "doHurtTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean lobecorp$captureShieldBlock(Entity target, ServerLevel level, DamageSource source, float damage,
	                                            Operation<Boolean> original, @Share("shieldBlocked") LocalBooleanRef blocked) {
		var resolved = (Object) this instanceof Sweeper sweeper ? sweeper.consumeMeleeContact(target, source) : source;
		return LcDamageUtil.captureShieldBlock(target, () -> original.call(target, level, resolved, damage), blocked);
	}

	@WrapOperation(method = "doHurtTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V"))
	private void lobecorp$shieldExtraKnockback(Mob mob, Entity target, float strength, Vec3 movement,
	                                           Operation<Void> original, @Share("shieldBlocked") LocalBooleanRef blocked) {
		original.call(mob, target, blocked.get() ? 0.0F : strength, movement);
	}

	@Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
	private void lobecorp$preventStunnedAttack(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (Stun.preventsActions((Mob) (Object) this) || ResourceBreakUtil.preventsCombat((Mob) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
