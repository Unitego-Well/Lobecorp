package org.unitego.lobecorp.api.damage.equipment;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.item.equipment.EgoWeaponDamageContext;

/// 本次原版近战伤害的装备快照；不持久化，不复用到其他DamageSource。
public interface IEquipmentDamageSource {
	@Nullable EgoWeaponDamageContext lobecorp$getEquipmentAttack();

	void lobecorp$setEquipmentAttack(EgoWeaponDamageContext context);
}
