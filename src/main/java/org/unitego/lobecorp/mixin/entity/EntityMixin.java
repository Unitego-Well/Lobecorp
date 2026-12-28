package org.unitego.lobecorp.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.unitego.lobecorp.conductor.control.ConductorMovement;
import org.unitego.seedoflight.api.control.EntityGrabUtil;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.entity.skill.MeleeApproachUtil;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@ModifyReturnValue(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
	private boolean lobecorp$combatAlliance(boolean original, Entity other) {
		Entity entity = (Entity) (Object) this;
		if (other == null || entity == other) {
			return original;
		}
		if (!CombatUtil.participates(entity) && !CombatUtil.participates(other)) {
			return original;
		}
		if (CombatUtil.isIndiscriminate(entity) || CombatUtil.isIndiscriminate(other)) {
			return false;
		}

		return original || CombatUtil.isAllied(entity, other);
	}

	@ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true, name = "delta")
	private Vec3 lobecorp$conductorUniformMovement(Vec3 movement, MoverType moverType, Vec3 originalMovement) {
		Entity entity = (Entity) (Object) this;
		var velocity = MeleeApproachUtil.consume(entity, moverType, movement);
		if (EntityGrabUtil.isHeld(entity)) return movement;
		return ConductorMovement.uniformMovement(entity, moverType, velocity);
	}
}
