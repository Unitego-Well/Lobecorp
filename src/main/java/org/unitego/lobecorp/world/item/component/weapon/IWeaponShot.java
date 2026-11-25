package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

@FunctionalInterface
public interface IWeaponShot {
	void shoot(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand, WeaponAttackPlan plan);

	default void shootFrom(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                       ItemStack sourceStack, WeaponAttackPlan plan) {
		shoot(level, owner, weapon, hand, plan);
	}

	@FunctionalInterface
	interface WithSource extends IWeaponShot {
		@Override
		default void shoot(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand, WeaponAttackPlan plan) {
			shootFrom(level, owner, weapon, hand, owner.getItemInHand(hand).copy(), plan);
		}

		@Override
		void shootFrom(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
		               ItemStack sourceStack, WeaponAttackPlan plan);
	}
}
