package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent.Resource;

public class ResourceLifecycle implements CombatResources.Lifecycle {
	@Override
	public float current(LivingEntity target, Resource resource) {
		return resource == Resource.SPIRIT ? LcDamageUtil.getRationality(target) : LcDamageUtil.getTheSoul(target);
	}

	@Override
	public void set(LivingEntity target, Resource resource, float amount) {
		if (resource == Resource.SPIRIT) {
			LcDamageUtil.setRationality(target, amount);
		} else {
			LcDamageUtil.setTheSoul(target, amount);
		}
	}

	@Override
	public float outgoing(LivingEntity attacker) {
		return ResourceBreakUtil.preventsCombat(attacker) ? 0 : ResourceBreakUtil.outgoingMultiplier(attacker);
	}

	@Override
	public void resume(LivingEntity target, float spirit, float soul, boolean injured) {
		LcDamageUtil.setRationality(target, spirit);
		LcDamageUtil.setTheSoul(target, soul);
		if (injured) {
			ResourceRecoveryUtil.onDamage(target);
		}
	}
}
