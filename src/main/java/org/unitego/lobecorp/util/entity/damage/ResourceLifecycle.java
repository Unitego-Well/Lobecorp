package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.seedoflight.api.combat.PanicType;
import org.unitego.seedoflight.api.combat.ResourceBreakState;
import org.unitego.seedoflight.api.combat.SoulType;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent.Resource;

public class ResourceLifecycle implements CombatResources.Lifecycle {
	@Override
	public ResourceBreakState snapshot(LivingEntity target) {
		return ResourceBreakUtil.state(target);
	}

	@Override
	public void setPanicType(LivingEntity target, Holder<PanicType> type) {
		ResourceBreakUtil.setPanicType(target, type);
	}

	@Override
	public void setSoulType(LivingEntity target, Holder<SoulType> type) {
		ResourceBreakUtil.setSoulType(target, type);
	}

	@Override
	public void interruptSkills(LivingEntity target) {
		if (!EntitySkillUtil.getActiveSkills(target).isEmpty()) {
			EntitySkillUtil.require(target).cancelAll(true);
		}
	}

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
