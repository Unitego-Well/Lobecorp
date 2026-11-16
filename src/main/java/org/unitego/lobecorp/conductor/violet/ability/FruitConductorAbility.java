package org.unitego.lobecorp.conductor.violet.ability;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.unitego.lobecorp.conductor.ability.EntitySkillConductorAbility;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitAttackSkill;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitBulletSkill;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitSelfDestructSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

public class FruitConductorAbility extends EntitySkillConductorAbility {
	public FruitConductorAbility(IEntitySkill<?> skill) {
		super(skill);
	}

	@Override
	public TargetKind targetKind() {
		return skill.logic() instanceof FruitSelfDestructSkill ? TargetKind.SELF : TargetKind.ENTITY;
	}

	@Override
	public RangeMetric rangeMetric() {
		return targetKind() == TargetKind.SELF ? RangeMetric.NONE : RangeMetric.DISTANCE;
	}

	@Override
	public double maximumRange(Mob mob) {
		return skill.logic() instanceof FruitAttackSkill ? FruitAttackSkill.RANGE : FruitBulletSkill.RANGE;
	}

	@Override
	public double displayRange(Mob mob) {
		return targetKind() == TargetKind.SELF ? FruitSelfDestructSkill.RADIUS : maximumRange(mob);
	}

	@Override
	public boolean isAvailable(Mob mob) {
		return !(skill.logic() instanceof FruitSelfDestructSkill)
				|| mob instanceof FruitOfUnderstanding fruit && fruit.readyToSelfDestruct();
	}

	@Override
	public boolean canTarget(Mob mob, LivingEntity target) {
		return mob instanceof FruitOfUnderstanding fruit && fruit.isValidTarget(target);
	}
}
