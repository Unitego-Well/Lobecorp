package org.unitego.lobecorp.world.entity.skill.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;

public interface EntitySkillEffects {
	TypedDataKey<Float> SNAPSHOT_DAMAGE = TypedDataKey.create();

	static boolean attributeDamage(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		if (!(runtime.owner().level() instanceof ServerLevel level) || !(fact.target() instanceof LivingEntity target)) {
			return false;
		}
		return hurt(runtime, fact, target, level, (float) (attackDamage(runtime) * amount));
	}

	static boolean melee(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		if (!attributeDamage(runtime, fact, amount)) {
			return false;
		}
		var target = fact.target();
		var owner = runtime.owner();
		var offset = target.position().subtract(owner.position()).multiply(1, 0, 1);
		var direction = offset.lengthSqr() > 0 ? offset.normalize() : Vec3.directionFromRotation(0, owner.getYRot());
		target.setDeltaMovement(target.getDeltaMovement().add(direction.scale(1.5)));
		target.hurtMarked = true;
		return true;
	}

	static boolean snapshotDamage(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		if (!(runtime.owner().level() instanceof ServerLevel level)) {
			return false;
		}
		if (fact.kind().equals("activate")) {
			runtime.setData(SNAPSHOT_DAMAGE, (float) (attackDamage(runtime) * amount));
			return true;
		}
		var damage = runtime.getData(SNAPSHOT_DAMAGE);
		return damage != null && fact.target() instanceof LivingEntity target && hurt(runtime, fact, target, level, damage);
	}

	static boolean sweeperAttack(EntitySkillRuntime<?> runtime, SkillFact fact, double finalMultiplier) {
		if (!(runtime.owner() instanceof Sweeper owner) || !(owner.level() instanceof ServerLevel level)
				|| !(fact.target() instanceof LivingEntity target)) {
			return false;
		}
		boolean applied = owner.doHurtTarget(level, target, runtime.sequenceStage() >= 2 ? (float) finalMultiplier : 1, fact.contact());
		if (applied) {
			runtime.markSuccessful();
		}
		return applied;
	}

	static boolean sweeperLanding(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		if (!(runtime.owner() instanceof Sweeper owner) || !(owner.level() instanceof ServerLevel level)
				|| !(fact.target() instanceof LivingEntity target) || !owner.doHurtTarget(level, target, (float) amount, fact.contact())) {
			return false;
		}
		target.knockback(1, owner.getX() - target.getX(), owner.getZ() - target.getZ());
		target.addEffect(new MobEffectInstance(LcMobEffects.STUN, 60, 0), owner);
		return true;
	}

	private static double attackDamage(EntitySkillRuntime<?> runtime) {
		var source = runtime.weaponSource();
		return source == null ? runtime.owner().getAttributeValue(Attributes.ATTACK_DAMAGE)
				: HandAttackAttributeUtil.damage(runtime.owner(), source.hand());
	}

	private static boolean hurt(EntitySkillRuntime<?> runtime, SkillFact fact, LivingEntity target, ServerLevel level, float damage) {
		var owner = runtime.owner();
		var source = LcDamageTypes.source(level, LcDamageTypes.IMPLICIT_RED_SKILL, owner, owner);
		boolean applied = target.hurtServer(level, fact.damageSource(source), damage);
		if (applied) {
			runtime.markSuccessful();
		}
		return applied;
	}
}
