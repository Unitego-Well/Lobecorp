package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.skill.QueenSkillUtil;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredAnim;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;
import org.unitego.lobecorp.world.hitbox.HitboxHitMode;
import org.unitego.lobecorp.world.hitbox.HitboxHitPolicy;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.CylinderSize;

/// 三阶段怪物专属终结技：扭曲版「以爱与恨之名」，超宽范围狂暴射线快速横扫追猎。
public class CataclysmBeamSkill extends EntitySkill<TheQueenOfHatred> {
	public static final double RANGE = 26.0;
	public static final double WIDTH = 2.4;
	private static final float TURN_RATIO = 1.1F;
	private static final float MAXIMUM_PITCH = 45.0F;
	private static final int HIT_INTERVAL_TICKS = 4;
	private static final TypedDataKey<Integer> HITBOX_ID = TypedDataKey.create();
	private static final HitboxHitPolicy HIT_POLICY =
			new HitboxHitPolicy(HitboxHitMode.INTERVAL, HIT_INTERVAL_TICKS, -1, -1);
	private static final HitboxTemplate HITBOX = new HitboxTemplate(
			new CylinderSize(WIDTH / 2.0, RANGE),
			target -> target instanceof LivingEntity living && living.isAlive(),
			CataclysmBeamSkill::applyHit);

	public CataclysmBeamSkill(Properties properties) {
		super(properties);
	}

	private static Vec3 origin(TheQueenOfHatred queen) {
		return queen.getBoundingBox().getCenter().add(0.0, 0.35, 0.0);
	}

	private static boolean applyHit(HitboxEffectContext context) {
		if (!(context.source() instanceof TheQueenOfHatred queen)
				|| !(context.target() instanceof LivingEntity target)
				|| !queen.isHatedTarget(target)) {
			return false;
		}
		boolean applied = SkillContactUtil.apply(context);
		if (applied) {
			Vec3 push = target.position().subtract(queen.position()).multiply(1.0, 0.0, 1.0);
			if (push.lengthSqr() > 1.0E-4) {
				Vec3 dir = push.normalize();
				target.setDeltaMovement(target.getDeltaMovement().add(dir.x * 0.6, 0.2, dir.z * 0.6));
				target.hurtMarked = true;
			}
		}
		return applied;
	}

	private static void aim(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		Vec3 targetPos = EntityFacingUtil.targetPosition(queen, runtime, true);
		if (targetPos != null) {
			EntityFacingUtil.aim(queen, targetPos, origin(queen), true, TURN_RATIO);
			queen.setXRot(Mth.clamp(queen.getXRot(), -MAXIMUM_PITCH, MAXIMUM_PITCH));
		}
		queen.lockSkillFacing();
	}

	private static void updateBeam(ServerLevel level, TheQueenOfHatred queen, HitboxInstance hitbox) {
		Vec3 start = origin(queen);
		Vec3 end = QueenSkillUtil.beamEndpoint(queen, start, start.add(queen.getLookAngle()), RANGE);
		Vec3 beam = end.subtract(start);
		if (beam.lengthSqr() <= 1.0E-4) {
			hitbox.deactivate();
			return;
		}
		hitbox.setPosition(start.add(beam.scale(0.5)));
		hitbox.setSize(new CylinderSize(WIDTH / 2.0, beam.length()));
		hitbox.setRotation(new Vec3(queen.getXRot() + 90.0, -queen.getYRot(), 0.0));
		hitbox.activate();
	}

	@Override
	public boolean canUse(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		return queen.isPhaseThree() && QueenSkillUtil.canTarget(queen, runtime, RANGE);
	}

	@Override
	public boolean prepareAim(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		Vec3 targetPos = EntityFacingUtil.targetPosition(queen, runtime, true);
		return targetPos == null || EntityFacingUtil.aim(queen, targetPos, origin(queen), true, TURN_RATIO);
	}

	@Override
	public void onWindupStart(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.playActionAnimation(TheQueenOfHatredAnim.SNAKE_CHARGE);
		aim(queen, runtime);
	}

	@Override
	public void onWindupTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		aim(queen, runtime);
	}

	@Override
	public void onActivate(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.playActionAnimation(TheQueenOfHatredAnim.SNAKE_LASER);
		queen.emitCallout(CalloutEvent.PHASE_THREE_WHISPER, runtime.target(LivingEntity.class), true);
		if (!(queen.level() instanceof ServerLevel level)) {
			return;
		}
		HitboxInstance hitbox = HitboxManager.create(HITBOX, level, origin(queen), runtime.skill().durationTicks(), runtime);
		hitbox.setSource(queen);
		hitbox.setHitPolicy(HIT_POLICY);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		runtime.setData(HITBOX_ID, hitbox.id());
		updateBeam(level, queen, hitbox);
	}

	@Override
	public void onTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		aim(queen, runtime);
		Integer id = runtime.getData(HITBOX_ID);
		if (queen.level() instanceof ServerLevel level && id != null) {
			HitboxInstance hitbox = HitboxManager.get(level, id);
			if (hitbox != null) {
				updateBeam(level, queen, hitbox);
			}
		}
	}

	@Override
	public void onEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		removeHitbox(queen, runtime);
		queen.stopActionAnimation();
	}

	@Override
	public void onRecoveryEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		removeHitbox(queen, runtime);
		queen.stopActionAnimation();
	}

	@Override
	public void onCancel(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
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
