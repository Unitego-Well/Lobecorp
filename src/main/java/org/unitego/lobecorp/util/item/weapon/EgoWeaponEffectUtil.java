package org.unitego.lobecorp.util.item.weapon;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponHitComponent;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponKillComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public class EgoWeaponEffectUtil {
	public static void hit(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float actual) {
		weapon.components(IWeaponHitComponent.class).forEach(component -> component.hit(owner, target, actual));
	}

	public static void killed(LivingEntity owner, LivingEntity target, DamageSource source) {
		var weapon = attributedWeapon(source);
		if (!owner.level().isClientSide() && weapon != null) {
			weapon.components(IWeaponKillComponent.class).forEach(component -> component.killed(owner, target));
		}
	}

	private static @Nullable IEgoWeapon attributedWeapon(DamageSource source) {
		var context = source.lobecorp$getEquipmentAttack();
		if (context != null) {
			return context.weapon();
		}

		var stack = source.lobecorp$getWeaponAttribution();
		if (stack == null) {
			stack = source.getWeaponItem();
		}
		return stack != null && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon item ? item : null;
	}
}
