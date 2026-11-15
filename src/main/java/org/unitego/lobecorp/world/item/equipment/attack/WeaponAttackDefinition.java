package org.unitego.lobecorp.world.item.equipment.attack;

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

	public abstract boolean remote();

}
