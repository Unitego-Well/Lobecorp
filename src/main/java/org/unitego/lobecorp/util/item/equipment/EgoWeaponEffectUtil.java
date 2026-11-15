package org.unitego.lobecorp.util.item.equipment;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.world.item.component.equipment.IWeaponHitComponent;
import org.unitego.lobecorp.world.item.component.equipment.IWeaponKillComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public class EgoWeaponEffectUtil {
	public static void hit(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float actual) {
		weapon.components(IWeaponHitComponent.class).forEach(component -> component.hit(owner, target, actual));
	}

	public static void killed(LivingEntity owner, LivingEntity target, net.minecraft.world.damagesource.DamageSource source) {
		var context = ((org.unitego.lobecorp.api.damage.equipment.IEquipmentDamageSource) source).lobecorp$getEquipmentAttack();
		var weapon = context != null ? context.weapon()
				: source.getWeaponItem() != null && source.getWeaponItem().getItem() instanceof IEgoWeapon item ? item : null;
		if (!owner.level().isClientSide() && weapon != null) {
			weapon.components(IWeaponKillComponent.class).forEach(component -> component.killed(owner, target));
		}
	}
}
