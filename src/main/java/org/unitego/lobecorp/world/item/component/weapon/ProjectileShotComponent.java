package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponShotEffect;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public record ProjectileShotComponent(double speed, int lifetime, boolean pierce, float falloff,
                                      boolean throughBlocks) implements IWeaponShot.WithSource {
	public ProjectileShotComponent {
		if (!Double.isFinite(speed) || speed <= 0 || lifetime <= 0
				|| !Float.isFinite(falloff) || falloff <= 0 || falloff > 1) {
			throw new IllegalArgumentException("Invalid projectile");
		}
	}

	@Override
	public void shootFrom(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                      ItemStack sourceStack, WeaponAttackPlan plan) {
		SkillVirtualEntities.add(new WeaponShotEffect(level, owner, weapon, sourceStack, plan, this));
	}
}
