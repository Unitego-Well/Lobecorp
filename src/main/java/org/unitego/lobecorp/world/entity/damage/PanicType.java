package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.world.entity.LivingEntity;

public abstract class PanicType {
	public abstract void onDepleted(LivingEntity entity);

	public void tick(LivingEntity entity) {
	}

	public void onRationalityChanged(LivingEntity entity) {
	}

	public float outgoingMultiplier(LivingEntity entity) {
		return 1.0F;
	}

	public boolean preventsCombat(LivingEntity entity) {
		return false;
	}

	public abstract void onRecovered(LivingEntity entity);
}
