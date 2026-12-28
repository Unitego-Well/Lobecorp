package org.unitego.lobecorp.util.entity.damage;

import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent.Resource;

public class ResourceLifecycle implements CombatResources.Lifecycle {
	@Override
	public boolean ownsIncoming(LivingIncomingDamageEvent event) {
		return LcDamageUtil.ownsIncoming(event);
	}

	@Override
	public void interruptSkills(LivingEntity target) {
		if (!EntitySkillUtil.getActiveSkills(target).isEmpty()) {
			EntitySkillUtil.require(target).cancelAll(true);
		}
	}

	@Override
	public void set(LivingEntity target, Resource resource, float amount) {
		if (resource == Resource.SPIRIT) {
			LcDamageUtil.setRationality(target, amount);
		} else {
			LcDamageUtil.setTheSoul(target, amount);
		}
	}
}
