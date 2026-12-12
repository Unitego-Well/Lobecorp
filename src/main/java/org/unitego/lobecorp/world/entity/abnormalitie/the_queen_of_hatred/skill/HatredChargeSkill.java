package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.network.tc.QueenSkillEffectPayload;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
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
import org.unitego.lobecorp.world.hitbox.geometry.CylinderSize;

/// 三阶段怪物专属突进技：贴地高速直线冲撞碾压沿途敌人。
public class HatredChargeSkill extends EntitySkill<TheQueenOfHatred> {
	public static final double MINIMUM_RANGE = 4.5;
	public static final double MAXIMUM_RANGE = 18.0;
	private static final double CHARGE_STEP_SPEED = 1.15;
	private static final double COLLISION_EPSILON = 1.0E-4;
	private static final TypedDataKey<Integer> HITBOX_ID = TypedDataKey.create();
	private static final HitboxTemplate HITBOX = new HitboxTemplate(
			new CylinderSize(2.2, 2.8),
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
					Vec3 forward = Vec3.directionFromRotation(0.0F, queen.getYRot());
					target.setDeltaMovement(target.getDeltaMovement().add(
							forward.x * 1.4, 0.65, forward.z * 1.4));
					target.hurtMarked = true;
				}
				return applied;
			}, HitboxPurpose.MELEE);

	public HatredChargeSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		if (!queen.isPhaseThree()) {
			return false;
		}
		Vec3 target = EntityFacingUtil.targetPosition(queen, runtime, false);
		if (target == null) {
			return false;
		}
		double distSqr = target.subtract(queen.position()).horizontalDistanceSqr();
		return distSqr >= MINIMUM_RANGE * MINIMUM_RANGE && distSqr <= MAXIMUM_RANGE * MAXIMUM_RANGE;
	}

	@Override
	public boolean prepareAim(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		Vec3 target = EntityFacingUtil.targetPosition(queen, runtime, false);
		return target != null && EntityFacingUtil.aim(queen, target, false);
	}

	@Override
	public void onWindupStart(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.playActionAnimation(TheQueenOfHatredAnim.SNAKE_CHARGE);
		queen.lockSkillFacing();
		Vec3 target = EntityFacingUtil.targetPosition(queen, runtime, false);
		Vec3 direction = target != null
				? EntityFacingUtil.horizontalDirection(queen, target)
				: Vec3.directionFromRotation(0.0F, queen.getYRot());
		runtime.setPlannedMovement(direction.scale(CHARGE_STEP_SPEED));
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
				runtime.skill().durationTicks() + 1, runtime);
		hitbox.follow(queen, new Vec3(0.0, queen.getBbHeight() * 0.5, 0.0), false);
		hitbox.setHitPolicy(HitboxHitPolicy.ONCE_PER_TARGET);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		hitbox.activate();
		runtime.setData(HITBOX_ID, hitbox.id());
	}

	@Override
	public void onTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.restoreSkillFacing();
		Vec3 step = runtime.plannedMovement();
		if (step == null) {
			return;
		}
		Vec3 before = queen.position();
		queen.setDeltaMovement(Vec3.ZERO);
		queen.move(MoverType.SELF, new Vec3(step.x, -0.05, step.z));
		if (queen.level() instanceof ServerLevel level) {
		}
		if (queen.horizontalCollision
				|| queen.position().subtract(before).horizontalDistanceSqr() < COLLISION_EPSILON) {
			EntitySkillUtil.endSkill(queen, this);
		}
	}

	@Override
	public void onEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.setDeltaMovement(Vec3.ZERO);
		removeHitbox(queen, runtime);
	}

	@Override
	public void onRecoveryEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		removeHitbox(queen, runtime);
		queen.stopActionAnimation();
	}

	@Override
	public void onCancel(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.setDeltaMovement(Vec3.ZERO);
		removeHitbox(queen, runtime);
		queen.stopActionAnimation();
	}

	private static void removeHitbox(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		Integer id = runtime.removeData(HITBOX_ID);
		if (id != null && queen.level() instanceof ServerLevel level) {
			HitboxManager.remove(level, id);
		}
	}
}
