package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.WaypointTransmitter;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.extensions.ILivingEntityExtension;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.ILivingEntityExpand;
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.lobecorp.world.effect.StunMobEffect;
import org.unitego.lobecorp.world.containment.room.ContainmentSight;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.entity.state.EntityStateTags.Lease;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;

import java.util.Stack;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements Attackable, WaypointTransmitter, ILivingEntityExtension, ILivingEntityExpand {
	@WrapOperation(method = "hasLineOfSight(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/ClipContext$Block;Lnet/minecraft/world/level/ClipContext$Fluid;D)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
	private BlockHitResult lobecorp$containmentSight(Level level, ClipContext context, Operation<BlockHitResult> original) {
		return ContainmentSight.clip(level, context);
	}
	@Shadow
	public float zza;
	@Shadow
	public float xxa;
	@Shadow
	public float yBodyRot;
	@Shadow
	public float yBodyRotO;
	@Shadow
	protected Stack<DamageContainer> damageContainers;
	@Unique
	private boolean lobecorp$shieldBlocked;
	@Unique
	private boolean lobecorp$capturingShieldBlock;
	@Unique
	private @Nullable DamageParticleHitContext lobecorp$damageParticleHit;
	@Unique
	private @Nullable Lease lobecorp$damageColorLease;

	public LivingEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	/// 在原版遍历脏属性前刷新四德派生值，防止遍历过程中向脏集合加入元素。
	@Inject(method = "refreshDirtyAttributes", at = @At("HEAD"))
	private void lobecorp$refreshChangedVirtues(CallbackInfo ci) {
		VirtueUtil.refreshChanged(lobecorp$getLivingEntity());
	}

	@Override
	public boolean lobecorp$isShieldBlocked() {
		return lobecorp$shieldBlocked;
	}

	@Override
	public void lobecorp$setShieldBlocked(boolean blocked) {
		lobecorp$shieldBlocked = blocked;
	}

	@Override
	public boolean lobecorp$isCapturingShieldBlock() {
		return lobecorp$capturingShieldBlock;
	}

	@Override
	public void lobecorp$setCapturingShieldBlock(boolean capture) {
		lobecorp$capturingShieldBlock = capture;
	}

	@Override
	@Nullable
	public DamageContainer lobecorp$getDamageContainer() {
		return damageContainers.isEmpty() ? null : damageContainers.peek();
	}

	@Override
	public @Nullable DamageParticleHitContext lobecorp$getDamageParticleHit() {
		return lobecorp$damageParticleHit;
	}

	@Override
	public void lobecorp$setDamageParticleHit(@Nullable DamageParticleHitContext hit) {
		lobecorp$damageParticleHit = hit;
	}

	@WrapMethod(method = "hurtServer")
	private boolean lobecorp$withShieldFeedback(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
		boolean previousBlocked = lobecorp$shieldBlocked;
		boolean captureThis = lobecorp$capturingShieldBlock;
		var previousLease = lobecorp$damageColorLease;
		lobecorp$damageColorLease = null;
		lobecorp$capturingShieldBlock = false;
		lobecorp$shieldBlocked = false;
		try {
			if (!EgoWeaponEventUtil.isNativeCandidate(source)) {
				return original.call(level, source, damage);
			}

			var target = lobecorp$getLivingEntity();
			var isolated = source.lobecorp$copyDamageSource();
			isolated.lobecorp$clearEquipmentAttack();
			var hit = DamageParticleHitContext.resolve(target, source);
			try (var ignored = DamageParticleHitContext.at(target, isolated, hit.position(), hit.melee())) {
				return MultiDamageUtil.mergeFollowUp(isolated, original.call(level, isolated, damage));
			} finally {
				isolated.lobecorp$setDamageBatch(null, false);
			}
		} finally {
			var lease = lobecorp$damageColorLease;
			lobecorp$damageColorLease = previousLease;
			if (lease != null) {
				lease.close();
			}
			lobecorp$capturingShieldBlock = captureThis;
			if (!captureThis) {
				lobecorp$shieldBlocked = previousBlocked;
			}
		}
	}

	@WrapOperation(method = "applyItemBlocking", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/BlocksAttacks;hurtBlockingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;FI)V"))
	private void lobecorp$limitBatchShieldWear(BlocksAttacks blocking, Level level, ItemStack stack, LivingEntity user,
	                                          InteractionHand hand, float blocked, int durability, Operation<Void> original) {
		var container = lobecorp$getDamageContainer();
		var batch = container == null ? null : container.getSource().lobecorp$getDamageBatch();
		if (batch != null && blocked > 0 && user instanceof Player && stack.isDamageableItem()) {
			int wear = durability < 0 ? blocking.itemDamage().apply(blocked) : durability;
			durability = batch.shieldDamage(wear);
		}

		original.call(blocking, level, stack, user, hand, blocked, durability);
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;hurtTime:I", opcode = 181))
	private void lobecorp$shieldHurtTime(LivingEntity entity, int value, Operation<Void> original) {
		if (!lobecorp$shieldBlocked) {
			original.call(entity, value);
		}
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;broadcastDamageEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
	private void lobecorp$shieldBroadcast(ServerLevel level, Entity entity, DamageSource source, Operation<Void> original) {
		if (!lobecorp$shieldBlocked) {
			original.call(level, entity, source);
		}
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
	private void lobecorp$shieldIndication(LivingEntity entity, double x, double z, Operation<Void> original) {
		if (!lobecorp$shieldBlocked) {
			original.call(entity, x, z);
		}
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;markHurt()V"))
	private void lobecorp$shieldImpact(LivingEntity entity, Operation<Void> original) {
		if (!lobecorp$shieldBlocked) {
			original.call(entity);
		}
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/common/CommonHooks;onEntityIncomingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/neoforged/neoforge/common/damagesource/DamageContainer;)Z",
			remap = false))
	private boolean lobecorp$retainDamageColor(LivingEntity entity, DamageContainer container, Operation<Boolean> original) {
		boolean canceled = original.call(entity, container);
		var context = LcDamageUtil.context(container);
		if (!canceled && context != null) {
			var key = EntityStateTags.key(switch (context.color()) {
				case PHYSICS -> "damage.color.red";
				case SPIRIT -> "damage.color.white";
				case EROSION -> "damage.color.black";
				case THE_SOUL -> "damage.color.blue";
			});
			lobecorp$damageColorLease = EntityStateTags.retain(entity, key);
		}

		return canceled;
	}

	@WrapMethod(method = "actuallyHurt")
	private void lobecorp$applyDamageChannels(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
		LcDamageUtil.actuallyHurt(lobecorp$getLivingEntity(), level, source, dmg, original);
	}

	@WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
	private void lobecorp$measureCompensation(LivingEntity entity, float health, Operation<Void> original) {
		LcDamageUtil.applyHealthDamage(entity, health, original);
	}

	@WrapMethod(method = "getDamageAfterMagicAbsorb")
	private float lobecorp$skipResourceHealthReduction(DamageSource damageSource, float damage, Operation<Float> original) {
		var context = LcDamageUtil.context(lobecorp$getDamageContainer());
		return context != null && context.isPrepared() && context.resourceOnly()
				? damage : original.call(damageSource, damage);
	}

	@Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
	private void lobecorp$preventStunnedStabAttack(EquipmentSlot weaponSlot, Entity target, float baseDamage,
	                                               boolean dealsDamage, boolean dealsKnockback, boolean dismounts, CallbackInfoReturnable<Boolean> cir) {
		if (StunMobEffect.preventsActions(lobecorp$getLivingEntity()) || ResourceBreakUtil.preventsCombat(lobecorp$getLivingEntity())) {
			cir.setReturnValue(false);
		}
	}

	@WrapOperation(method = "stabAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean lobecorp$captureStabShieldBlock(Entity target, ServerLevel level, DamageSource source, float damage,
	                                                Operation<Boolean> original, @Share("shieldBlocked") LocalBooleanRef blocked) {
		return LcDamageUtil.captureShieldBlock(target, () -> original.call(target, level, source, damage), blocked);
	}

	@WrapOperation(method = "stabAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V"))
	private void lobecorp$shieldStabKnockback(LivingEntity entity, Entity target, float strength, Vec3 movement,
	                                          Operation<Void> original, @Share("shieldBlocked") LocalBooleanRef blocked) {
		original.call(entity, target, blocked.get() ? 0.0F : strength, movement);
	}

	/// 原版死亡流程直接清空效果表，因此需要在清空前主动移除效果提供的属性修饰符。
	@Inject(
			method = "triggerOnDeathMobEffects",
			at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V")
	)
	private void lobecorp$removeDeathEffectAttributeModifiers(
			ServerLevel level, Entity.RemovalReason reason, CallbackInfo ci
	) {
		LivingEntity entity = lobecorp$getLivingEntity();
		for (MobEffectInstance effect : entity.getActiveEffects()) {
			effect.getEffect().value().removeAttributeModifiers(entity.getAttributes());
		}
	}

	@ModifyExpressionValue(
			method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEffectiveAi()Z", ordinal = 1)
	)
	private boolean lobecorp$allowStunnedMobTravel(boolean effectiveAi) {
		LivingEntity entity = lobecorp$getLivingEntity();
		return effectiveAi || entity instanceof Mob mob && LcMobEffects.STUN.get().isAiDisabledMob(mob);
	}

	/// 只清除步行输入驱动，保留按键、重力、击退和主动位移。
	@Inject(method = "aiStep", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;applyInput()V", shift = At.Shift.AFTER))
	private void lobecorp$blockMoveInput(CallbackInfo callback) {
		LivingEntity entity = lobecorp$getLivingEntity();
		if (!entity.isPassenger() && EntityStateTypes.BLOCK_MOVE_INPUT.resolve(entity)) {
			zza = 0;
			xxa = 0;
		}
	}

	@Unique
	private @NonNull LivingEntity lobecorp$getLivingEntity() {
		return (LivingEntity) (Object) this;
	}

	/// 出招时固定身体朝向，其他状态仍可要求身体对齐头部。
	@Inject(method = "tick", at = @At("TAIL"))
	private void lobecorp$alignBodyToHead(CallbackInfo callback) {
		LivingEntity entity = lobecorp$getLivingEntity();
		float lockedYaw = EntityStateTypes.LOCK_BODY_YAW.resolve(entity);
		if (!entity.isPassenger() && !Float.isNaN(lockedYaw)) {
			if (entity.level().isClientSide()) {
				return;
			}

			entity.setYBodyRot(lockedYaw);
			float lockedPitch = EntityStateTypes.LOCK_ATTACK_PITCH.resolve(entity);
			if (!Float.isNaN(lockedPitch)) {
				entity.setYHeadRot(lockedYaw);
				if (!(entity instanceof Player) || EntityStateTypes.FORCE_ATTACK_VIEW.resolve(entity)) {
					entity.setYRot(lockedYaw);
					entity.setXRot(lockedPitch);
				}
			}

			return;
		}
		if (!entity.isPassenger() && EntityStateTypes.ALIGN_BODY_TO_HEAD.resolve(entity)) {
			float head = entity.getYHeadRot();
			yBodyRot = head;
			entity.setYBodyRot(head);
		}
	}
}
