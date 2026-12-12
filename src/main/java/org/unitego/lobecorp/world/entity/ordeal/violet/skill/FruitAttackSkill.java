package org.unitego.lobecorp.world.entity.ordeal.violet.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;

@SuppressWarnings("resource")
public class FruitAttackSkill extends EntitySkill<FruitOfUnderstanding> {
	public static final double RANGE = 3.5;

	public FruitAttackSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isBasicAttack() {
		return true;
	}

	@Override
	public boolean canUse(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		return runtime.target() instanceof LivingEntity target && fruit.isValidTarget(target)
				&& fruit.distanceToSqr(target) <= RANGE * RANGE && fruit.hasLineOfSight(target);
	}

	@Override
	public boolean usesMeleeControls() {
		return true;
	}

	@Override
	public boolean prepareAim(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		var target = runtime.target(LivingEntity.class);
		return target != null && EntityFacingUtil.aim(fruit, target.getBoundingBox().getCenter(), false);
	}

	@Override
	public void onWindupStart(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		fruit.playAction("normal_attack");
	}

	@Override
	public void onActivate(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (!(fruit.level() instanceof ServerLevel level)) {
			return;
		}

		var template = new HitboxTemplate(new SphereSize(RANGE),
				candidate -> candidate == runtime.target() && fruit.isValidTarget(candidate)
						&& fruit.distanceToSqr(candidate) <= RANGE * RANGE, SkillContactUtil::apply, HitboxPurpose.MELEE);
		var hitbox = HitboxManager.create(template, level, fruit.position(), 1, runtime);
		hitbox.activate();
	}

	@Override
	public void onRecoveryEnd(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		fruit.stopAction();
	}

	@Override
	public void onCancel(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		fruit.stopAction();
	}
}
