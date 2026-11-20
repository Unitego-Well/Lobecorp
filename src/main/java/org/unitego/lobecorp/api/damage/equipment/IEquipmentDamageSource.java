package org.unitego.lobecorp.api.damage.equipment;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.NoMixinException;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponDamageContext;

/// 本次原版近战伤害的装备快照；不持久化，不复用到其他DamageSource。
public interface IEquipmentDamageSource {
	default @Nullable EgoWeaponDamageContext lobecorp$getEquipmentAttack() {
		throw new NoMixinException();
	}

	default void lobecorp$setEquipmentAttack(EgoWeaponDamageContext context) {
		throw new NoMixinException();
	}
}
