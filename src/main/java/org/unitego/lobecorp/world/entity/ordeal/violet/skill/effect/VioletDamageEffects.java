package org.unitego.lobecorp.world.entity.ordeal.violet.skill.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;

@SuppressWarnings("resource")
public class VioletDamageEffects {
	public static boolean melee(EntitySkillRuntime<?> runtime, SkillFact fact, double multiplier) {
		if (!(runtime.owner() instanceof FruitOfUnderstanding fruit) || !(fact.target() instanceof LivingEntity target)) {
			return false;
		}

		boolean accepted = damage(fruit, target, (float) (fruit.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier));
		if (accepted) {
			fruit.onSuccessfulAttack();
			runtime.markSuccessful();
		}

		return accepted;
	}

	public static boolean fixed(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		return fact.target() instanceof LivingEntity target && damage(runtime.owner(), target, (float) amount);
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, float amount) {
		if (!(owner.level() instanceof ServerLevel level)) {
			return false;
		}

		var source = owner.damageSources().mobAttack(owner);
		source.lobecorp$setLcDamageType(LcDamageType.EROSION);
		return target.hurtServer(level, source, amount);
	}
}
