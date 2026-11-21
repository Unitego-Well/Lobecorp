package org.unitego.lobecorp.world.item.equipment.weapon.attack;

public class MeleeAttackDefinition extends WeaponAttackDefinition {
	public MeleeAttackDefinition(double range) {
		super(range);
	}

	@Override
	public boolean remote() {
		return false;
	}

}
