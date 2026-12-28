package org.unitego.lobecorp;

import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponAttackTrigger;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoldRushTest {
	@Test
	void equipmentOwnsTheOnlyAttackRoll() {
		var weapon = assertInstanceOf(IEgoWeapon.class, IEgoWeapon.provider(EgoWeaponItems.GOLD_RUSH.get()));
		assertTrue(weapon.components(IWeaponAttackTrigger.class).isEmpty());
	}
}
