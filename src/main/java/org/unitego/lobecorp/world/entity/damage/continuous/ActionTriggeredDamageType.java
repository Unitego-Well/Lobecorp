package org.unitego.lobecorp.world.entity.damage.continuous;

public class ActionTriggeredDamageType extends ContinuousDamageType {
	public ActionTriggeredDamageType(float defaultDamage, int defaultInterval) {
		super(defaultDamage, defaultInterval);
	}

	@Override
	public boolean periodic() {
		return false;
	}
}
