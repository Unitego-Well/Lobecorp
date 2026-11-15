package org.unitego.lobecorp.world.entity.damage.continuous;

public class PeriodicDamageType extends ContinuousDamageType {
	public PeriodicDamageType(float defaultDamage, int defaultInterval) {
		super(defaultDamage, defaultInterval);
	}

	@Override
	public boolean periodic() {
		return true;
	}
}
