package org.unitego.lobecorp.world.item.equipment.attack;

public class MeleeAttackDefinition extends WeaponAttackDefinition {
	public MeleeAttackDefinition(double range) {
		super(range);
	}

	@Override
	public boolean remote() {
		return false;
	}

}
