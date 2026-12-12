package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.network.tc.QueenSkillEffectPayload;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredAnim;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.hitbox.HitboxHitPolicy;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SectorCylinderSize;

/// 三阶段怪物专属近战：短距前扑撕咬，替代人形普攻。
public class MonsterBiteSkill extends EntitySkill<TheQueenOfHatred> {
	public static final double RANGE = 4.5;
	private static final double LUNGE_SPEED = 0.65;
	private static final double BITE_HEIGHT = 3.0;
	private static final double BITE_ANGLE_DEGREES = 100.0;
	private static final HitboxTemplate HITBOX = new HitboxTemplate(
			new SectorCylinderSize(RANGE, BITE_HEIGHT, BITE_ANGLE_DEGREES),
			target -> target instanceof LivingEntity living && living.isAlive(),
			context -> {
				if (!(context.source() instanceof TheQueenOfHatred queen)
						|| !(context.target() instanceof LivingEntity target)
						|| !queen.isHatedTarget(target)) {
					return false;
				}
				boolean applied = SkillContactUtil.apply(context);
				if (applied) {
					QueenSkillEffectPayload.send(context.level(), QueenSkillEffectPayload.Kind.HATRED_RUPTURE,
							target.getBoundingBox().getCenter());
				}
				return applied;
			}, HitboxPurpose.MELEE);

	public MonsterBiteSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		return queen.isPhaseThree();
	}

	@Override
	public boolean prepareAim(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		return EntityFacingUtil.aim(queen, EntityFacingUtil.targetPosition(queen, runtime, false), false);
	}

	@Override
	public void onWindupStart(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.playActionAnimation(TheQueenOfHatredAnim.SNAKE_CHARGE);
		queen.lockSkillFacing();
	}

	@Override
	public void onWindupTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.restoreSkillFacing();
	}

	@Override
	public void onActivate(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		if (!(queen.level() instanceof ServerLevel level)) {
			return;
		}
		HitboxInstance hitbox = HitboxManager.create(HITBOX, level, queen.position(),
				HitboxManager.CURRENT_TICK_DURATION, runtime);
		hitbox.followYaw(queen, new Vec3(0.0, queen.getBbHeight() * 0.5, 0.0));
		hitbox.setHitPolicy(HitboxHitPolicy.ONCE_PER_TARGET);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		hitbox.activate();
	}

	@Override
	public void onTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.restoreSkillFacing();
		Vec3 forward = Vec3.directionFromRotation(0.0F, queen.getYRot()).scale(LUNGE_SPEED);
		queen.move(MoverType.SELF, new Vec3(forward.x, -0.05, forward.z));
	}

	@Override
	public void onEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.setDeltaMovement(Vec3.ZERO);
	}

	@Override
	public void onRecoveryEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
	}

	@Override
	public void onCancel(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.setDeltaMovement(Vec3.ZERO);
		queen.stopActionAnimation();
	}
}
