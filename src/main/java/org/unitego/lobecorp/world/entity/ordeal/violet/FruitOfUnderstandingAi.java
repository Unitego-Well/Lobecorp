package org.unitego.lobecorp.world.entity.ordeal.violet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.unitego.lobecorp.conductor.control.ConductorWork;
import org.unitego.lobecorp.registry.world.entity.skill.VioletOrdealSkills;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitAttackSkill;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.FruitBulletSkill;

import java.util.EnumSet;

@SuppressWarnings("resource")
public class FruitOfUnderstandingAi extends Goal {
	private static final int NAVIGATION_INTERVAL_TICKS = 10;
	private static final float CLOSE_BULLET_CHANCE = 0.3F;
	private final FruitOfUnderstanding fruit;

	public FruitOfUnderstandingAi(FruitOfUnderstanding fruit) {
		this.fruit = fruit;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	public static void registerGoals(FruitOfUnderstanding fruit) {
		fruit.goalSelector.addGoal(0, new FloatGoal(fruit));
		fruit.goalSelector.addGoal(2, new FruitOfUnderstandingAi(fruit));
		fruit.goalSelector.addGoal(4, new RandomStrollGoal(fruit, 0.6));
		fruit.goalSelector.addGoal(6, new RandomLookAroundGoal(fruit));
		fruit.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(fruit, LivingEntity.class, true,
				(target, _) -> fruit.isValidTarget(target)));
	}

	@Override
	public boolean canUse() {
		return !ConductorWork.active(fruit) && (fruit.readyToSelfDestruct() || fruit.getTarget() != null);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (EntitySkillUtil.hasActiveSkills(fruit)) {
			if (EntitySkillUtil.getActiveSkills(fruit).stream().anyMatch(runtime -> runtime.skill().locksNavigation())) {
				fruit.getNavigation().stop();
			} else if (fruit.getTarget() != null) {
				followTarget(fruit.getTarget());
			}
			return;
		}

		if (fruit.readyToSelfDestruct()) {
			EntitySkillUtil.cast(fruit, VioletOrdealSkills.FRUIT_SELF_DESTRUCT.get());
			return;
		}

		var target = fruit.getTarget();
		if (target == null || !fruit.isValidTarget(target)) {
			fruit.setTarget(null);
			return;
		}

		double distance = fruit.distanceTo(target);
		boolean shoot = distance <= FruitBulletSkill.RANGE && (distance >= FruitBulletSkill.PREFERRED_MIN_RANGE
				|| fruit.getRandom().nextFloat() < CLOSE_BULLET_CHANCE);
		if (shoot && EntitySkillUtil.require(fruit).canBeginCast(VioletOrdealSkills.FRUIT_BULLETS.get())) {
			EntitySkillUtil.cast(fruit, VioletOrdealSkills.FRUIT_BULLETS.get(), target, null);
			return;
		}

		if (distance <= FruitAttackSkill.RANGE && fruit.hasLineOfSight(target)) {
			EntitySkillUtil.cast(fruit, VioletOrdealSkills.FRUIT_ATTACK.get(), target, null);
			return;
		}

		followTarget(target);
	}

	private void followTarget(LivingEntity target) {
		fruit.getLookControl().setLookAt(target);
		if (fruit.level() instanceof ServerLevel level && level.getGameTime() % NAVIGATION_INTERVAL_TICKS == 0) {
			fruit.getNavigation().moveTo(target, 0.4);
		}
	}

	@Override
	public void stop() {
		fruit.getNavigation().stop();
	}
}
