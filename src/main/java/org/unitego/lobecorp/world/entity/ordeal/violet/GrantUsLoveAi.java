package org.unitego.lobecorp.world.entity.ordeal.violet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;

import java.util.EnumSet;

public class GrantUsLoveAi extends Goal {
	private final GrantUsLove grant;

	public GrantUsLoveAi(GrantUsLove grant) {
		this.grant = grant;
		setFlags(EnumSet.of(Flag.LOOK));
	}

	public static void registerGoals(GrantUsLove grant) {
		grant.goalSelector.addGoal(1, new GrantUsLoveAi(grant));
		grant.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(grant, LivingEntity.class, true,
				(target, _) -> grant.isValidTarget(target)));
	}

	@Override
	public boolean canUse() {
		var target = grant.getTarget();
		return target != null && grant.isValidTarget(target);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		var target = grant.getTarget();
		if (target != null) {
			EntityFacingUtil.aim(grant, target.getBoundingBox().getCenter(), false);
		}
	}
}
