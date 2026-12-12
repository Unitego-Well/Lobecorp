package org.unitego.lobecorp.mixin.conductor.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.conductor.control.ConductorController;

@Mixin(Brain.class)
public abstract class BrainConductorMixin {
	@Unique
	private @Nullable Mob lobecorp$tickingOwner;

	@WrapMethod(method = "tick")
	private void lobecorp$withConductorBrainOwner(ServerLevel level, LivingEntity body, Operation<Void> original) {
		var previous = lobecorp$tickingOwner;
		lobecorp$tickingOwner = body instanceof Mob mob ? mob : null;
		try {
			original.call(level, body);
		} finally {
			lobecorp$tickingOwner = previous;
		}
	}

	@Inject(method = "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;)V",
			at = @At("HEAD"), cancellable = true)
	private void lobecorp$filterConductorAttackTarget(MemoryModuleType<?> type, Object value, CallbackInfo callback) {
		if ((type == MemoryModuleType.ATTACK_TARGET || type == MemoryModuleType.ROAR_TARGET
				|| type == MemoryModuleType.NEAREST_ATTACKABLE) && value instanceof LivingEntity target
				&& lobecorp$tickingOwner != null && ConductorController.shouldBlockBrainTarget(lobecorp$tickingOwner, target)) {
			callback.cancel();
		}
	}

	@Inject(method = "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;J)V",
			at = @At("HEAD"), cancellable = true)
	private void lobecorp$filterConductorExpiringAttackTarget(MemoryModuleType<?> type, Object value,
	                                                          long tileToLive, CallbackInfo callback) {
		if ((type == MemoryModuleType.ATTACK_TARGET || type == MemoryModuleType.ROAR_TARGET
				|| type == MemoryModuleType.NEAREST_ATTACKABLE) && value instanceof LivingEntity target
				&& lobecorp$tickingOwner != null && ConductorController.shouldBlockBrainTarget(lobecorp$tickingOwner, target)) {
			callback.cancel();
		}
	}
}
