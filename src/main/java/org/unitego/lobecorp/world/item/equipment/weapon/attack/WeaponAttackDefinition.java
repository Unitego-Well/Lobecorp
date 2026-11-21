package org.unitego.lobecorp.world.item.equipment.weapon.attack;

import net.minecraft.world.InteractionHand;

public abstract class WeaponAttackDefinition {
	private final double range;

	protected WeaponAttackDefinition(double range) {
		if (!Double.isFinite(range) || range <= 0) {
			throw new IllegalArgumentException("Attack range must be positive");
		}
		this.range = range;
	}

	public double range() {
		return range;
	}

	public boolean allows(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND;
	}

	public abstract boolean remote();

}
