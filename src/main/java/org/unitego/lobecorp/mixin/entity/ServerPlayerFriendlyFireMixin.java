package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.world.item.component.equipment.TargetFilterComponent;

@Mixin(ServerPlayer.class)
public class ServerPlayerFriendlyFireMixin {
	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/server/level/ServerPlayer;canHarmPlayer(Lnet/minecraft/world/entity/player/Player;)Z"))
	private boolean lobecorp$allowWeaponFriendlyFire(ServerPlayer victim, Player attacker, Operation<Boolean> original,
	                                                 ServerLevel level, DamageSource source, float damage) {
		if (original.call(victim, attacker)) {
			return true;
		}
		var attack = source.lobecorp$getEquipmentAttack();
		return victim != attacker && level.isPvpAllowed() && attack != null && TargetFilterComponent.allowsFriendlyFire(attack.weapon());
	}
}
