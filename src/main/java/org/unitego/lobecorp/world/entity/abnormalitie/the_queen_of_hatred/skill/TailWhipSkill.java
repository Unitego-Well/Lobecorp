package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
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
import org.unitego.lobecorp.world.hitbox.geometry.CylinderSize;

/// 三阶段怪物专属范围技：大范围贴地尾鞭横扫，附带强击飞与短暂眩晕。
public class TailWhipSkill extends EntitySkill<TheQueenOfHatred> {
	public static final double RADIUS = 6.5;
	private static final double HEIGHT = 3.0;
	private static final double HORIZONTAL_KNOCKBACK = 1.65;
	private static final double VERTICAL_KNOCKBACK = 0.55;
	private static final int STUN_TICKS = 30;
	private static final HitboxTemplate HITBOX = new HitboxTemplate(
			new CylinderSize(RADIUS, HEIGHT),
			target -> target instanceof LivingEntity living && living.isAlive(),
			context -> {
				if (!(context.source() instanceof TheQueenOfHatred queen)
						|| !(context.target() instanceof LivingEntity target)
						|| !queen.isHatedTarget(target)) {
					return false;
				}
				boolean applied = SkillContactUtil.apply(context);
				if (applied) {
					target.addEffect(new MobEffectInstance(LcMobEffects.STUN, STUN_TICKS, 0));
					QueenSkillEffectPayload.send(context.level(), QueenSkillEffectPayload.Kind.HATRED_RUPTURE,
							target.getBoundingBox().getCenter());
					Vec3 push = target.position().subtract(queen.position()).multiply(1.0, 0.0, 1.0);
					Vec3 dir = push.lengthSqr() > 1.0E-4 ? push.normalize()
							: Vec3.directionFromRotation(0.0F, queen.getYRot());
					target.setDeltaMovement(target.getDeltaMovement().add(
							dir.x * HORIZONTAL_KNOCKBACK, VERTICAL_KNOCKBACK, dir.z * HORIZONTAL_KNOCKBACK));
					target.hurtMarked = true;
				}
				return applied;
			}, HitboxPurpose.MELEE);

	public TailWhipSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		return queen.isPhaseThree();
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
		hitbox.follow(queen, new Vec3(0.0, HEIGHT * 0.5, 0.0), false);
		hitbox.setHitPolicy(HitboxHitPolicy.ONCE_PER_TARGET);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		hitbox.activate();
		QueenSkillEffectPayload.send(level, QueenSkillEffectPayload.Kind.SERPENT_TAIL_WHIP,
				queen.position(), queen.getYRot(), 1.0F);
	}

	@Override
	public void onEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
	}

	@Override
	public void onRecoveryEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
	}

	@Override
	public void onCancel(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
	}
}
