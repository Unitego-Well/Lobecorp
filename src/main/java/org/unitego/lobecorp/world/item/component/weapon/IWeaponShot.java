package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public interface IWeaponShot {
	void shoot(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand, WeaponAttackPlan plan);
}
