package org.unitego.lobecorp.world.entity.ordeal.violet.skill.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;

@SuppressWarnings("resource")
public class VioletDamageEffects {
	public static boolean melee(EntitySkillRuntime<?> runtime, SkillFact fact, double multiplier) {
		if (!(runtime.owner() instanceof FruitOfUnderstanding fruit) || !(fact.target() instanceof LivingEntity target)) {
			return false;
		}

		boolean accepted = damage(fruit, target, (float) (fruit.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier), fact.contact());
		if (accepted) {
			fruit.onSuccessfulAttack();
			runtime.markSuccessful();
		}

		return accepted;
	}

	public static boolean fixed(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		return fact.target() instanceof LivingEntity target && damage(runtime.owner(), target, (float) amount, fact.contact());
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, float amount) {
		return damage(owner, target, amount, null);
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, float amount, @Nullable HitboxEffectContext contact) {
		if (!(owner.level() instanceof ServerLevel level)) {
			return false;
		}

		var source = LcDamageTypes.source(level, LcDamageTypes.SKILL.key(LcDamageType.EROSION), owner, owner);
		return target.hurtServer(level, contact == null ? source : contact.damageSource(source), amount);
	}
}
