package org.unitego.lobecorp.world.entity.ordeal.violet.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.effect.FruitBullet;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

@SuppressWarnings("resource")
public class FruitBulletSkill extends EntitySkill<FruitOfUnderstanding> {
	public static final double RANGE = 10;
	public static final double PREFERRED_MIN_RANGE = 5;
	private static final int MIN_BULLETS = 5;
	private static final int MAX_BULLETS = 7;
	private static final double SPREAD_DEGREES = 120;

	public FruitBulletSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		return runtime.target() instanceof LivingEntity target && fruit.isValidTarget(target)
				&& fruit.distanceToSqr(target) <= RANGE * RANGE && fruit.hasLineOfSight(target);
	}

	@Override
	public boolean prepareAim(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		var target = runtime.target(LivingEntity.class);
		return target != null && EntityFacingUtil.aim(fruit, target.getBoundingBox().getCenter(), false);
	}

	@Override
	public void onWindupStart(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		fruit.playAction("bullet_attack");
	}

	@Override
	public void onActivate(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (!(fruit.level() instanceof ServerLevel level) || !canUse(fruit, runtime)) {
			return;
		}

		int count = MIN_BULLETS + fruit.getRandom().nextInt(MAX_BULLETS - MIN_BULLETS + 1);
		var direction = fruit.getLookAngle();
		var origin = fruit.position().add(0, 1.5, 0);
		for (int index = 0; index < count; index++) {
			double yaw = Math.toRadians((fruit.getRandom().nextFloat() - 0.5) * SPREAD_DEGREES);
			double pitch = Math.toRadians((fruit.getRandom().nextFloat() - 0.3) * 35 + 40);
			var spread = new Vec3(
					(direction.x * Math.cos(yaw) - direction.z * Math.sin(yaw)) * Math.cos(pitch),
					direction.y * Math.cos(pitch) + Math.sin(pitch),
					(direction.x * Math.sin(yaw) + direction.z * Math.cos(yaw)) * Math.cos(pitch));
			VirtualEntities.add(new FruitBullet(level, fruit, origin, spread.normalize()));
		}

		runtime.markSuccessful();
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
