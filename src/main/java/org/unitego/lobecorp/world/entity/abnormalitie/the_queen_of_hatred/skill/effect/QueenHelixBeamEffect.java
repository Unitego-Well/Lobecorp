package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;
import org.unitego.lobecorp.world.hitbox.HitboxHitMode;
import org.unitego.lobecorp.world.hitbox.HitboxHitPolicy;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.CylinderSize;
import org.unitego.lobecorp.world.virtualentity.SkillVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

/// 憎恶皇后二阶段入场「绿午夜」式 8 道球形 3D 旋转激光：球面均匀 8 方向，爆发期做 3D 360° 复合旋转，默认被实心方块截断。
public class QueenHelixBeamEffect extends SkillVirtualEntity {
	public static final int BEAM_COUNT = 8;
	public static final double RANGE = 24.0;
	public static final double BEAM_WIDTH = 1.0;
	public static final int WINDUP_TICKS = 30;
	public static final int SWEEP_TICKS = 100;
	public static final int TOTAL_TICKS = WINDUP_TICKS + SWEEP_TICKS;
	public static final double SWEEP_YAW_DEGREES = 360.0;
	public static final double SWEEP_PITCH_DEGREES = 180.0;
	public static final double SWEEP_ROLL_DEGREES = 90.0;
	private static final int HIT_COOLDOWN_TICKS = 5;
	private static final double KNOCKBACK_STRENGTH = 0.45;
	private static final double INV_SQRT_3 = 1.0 / Math.sqrt(3.0);

	/// 立方体 8 顶点对应的球面均匀 8 方向单位向量。
	private static final Vec3[] BASE_DIRECTIONS = {
			new Vec3(INV_SQRT_3, INV_SQRT_3, INV_SQRT_3),
			new Vec3(-INV_SQRT_3, INV_SQRT_3, INV_SQRT_3),
			new Vec3(INV_SQRT_3, -INV_SQRT_3, INV_SQRT_3),
			new Vec3(-INV_SQRT_3, -INV_SQRT_3, INV_SQRT_3),
			new Vec3(INV_SQRT_3, INV_SQRT_3, -INV_SQRT_3),
			new Vec3(-INV_SQRT_3, INV_SQRT_3, -INV_SQRT_3),
			new Vec3(INV_SQRT_3, -INV_SQRT_3, -INV_SQRT_3),
			new Vec3(-INV_SQRT_3, -INV_SQRT_3, -INV_SQRT_3)
	};

	private static final HitboxHitPolicy HIT_POLICY =
			new HitboxHitPolicy(HitboxHitMode.INTERVAL, HIT_COOLDOWN_TICKS, -1, -1);
	private static final HitboxTemplate HITBOX = new HitboxTemplate(
			new CylinderSize(BEAM_WIDTH / 2.0, RANGE),
			target -> target instanceof LivingEntity living && living.isAlive(),
			QueenHelixBeamEffect::applyHit);

	private final @Nullable TheQueenOfHatred sourceQueen;
	private final @Nullable EntitySkillRuntime<TheQueenOfHatred> sourceRuntime;
	private final int[] hitboxIds = new int[BEAM_COUNT];
	private boolean hitboxesCreated;

	public QueenHelixBeamEffect(VirtualEntityType<?> type, Level level) {
		super(type, level);
		sourceQueen = null;
		sourceRuntime = null;
	}

	public QueenHelixBeamEffect(ServerLevel level, Vec3 position, TheQueenOfHatred queen,
	                            EntitySkillRuntime<TheQueenOfHatred> runtime) {
		super(VirtualEntityTypes.QUEEN_HELIX_BEAM.get(),
				level, position, TOTAL_TICKS, queen, true, runtime, true);
		sourceQueen = queen;
		sourceRuntime = runtime;
	}

	public static Quaternionf sweepRotation(float elapsedTicks) {
		if (elapsedTicks <= WINDUP_TICKS) {
			return new Quaternionf();
		}
		double progress = Math.clamp((elapsedTicks - WINDUP_TICKS) / (double) SWEEP_TICKS, 0.0, 1.0);
		return new Quaternionf()
				.rotateY((float) Math.toRadians(progress * SWEEP_YAW_DEGREES))
				.rotateX((float) Math.toRadians(progress * SWEEP_PITCH_DEGREES))
				.rotateZ((float) Math.toRadians(progress * SWEEP_ROLL_DEGREES));
	}

	public static Vec3 beamDirection(int index, float elapsedTicks) {
		Vec3 base = BASE_DIRECTIONS[Math.floorMod(index, BEAM_COUNT)];
		if (elapsedTicks <= WINDUP_TICKS) {
			return base;
		}
		Vector3f rotated = new Vector3f((float) base.x, (float) base.y, (float) base.z);
		sweepRotation(elapsedTicks).transform(rotated);
		return new Vec3(rotated.x, rotated.y, rotated.z).normalize();
	}

	public static Vec3 clipEndpoint(Level level, Vec3 origin, Vec3 direction) {
		Vec3 target = origin.add(direction.scale(RANGE));
		return level.clip(new ClipContext(origin, target,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
				CollisionContext.empty())).getLocation();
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
				target.setDeltaMovement(target.getDeltaMovement().add(
						dir.x * KNOCKBACK_STRENGTH, 0.15, dir.z * KNOCKBACK_STRENGTH));
				target.hurtMarked = true;
			}
		}
		return applied;
	}

	@Override
	protected void tickEffect() {
		if (sourceQueen == null || sourceRuntime == null || !sourceQueen.isAlive()) {
			remove();
			return;
		}

		Vec3 origin = sourceQueen.getBoundingBox().getCenter();
		setPosition(origin);

		int age = ageTicks();
		if (age <= WINDUP_TICKS) {
			return;
		}

		ServerLevel level = serverLevel();
		if (!hitboxesCreated) {
			hitboxesCreated = true;
			for (int index = 0; index < BEAM_COUNT; index++) {
				HitboxInstance hitbox = HitboxManager.create(HITBOX, level, origin, SWEEP_TICKS + 2, sourceRuntime);
				hitbox.setSource(sourceQueen);
				hitbox.setHitPolicy(HIT_POLICY);
				hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
				hitboxIds[index] = hitbox.id();
			}
		}

		for (int index = 0; index < BEAM_COUNT; index++) {
			HitboxInstance hitbox = HitboxManager.get(level, hitboxIds[index]);
			if (hitbox == null) {
				continue;
			}
			Vec3 direction = beamDirection(index, age);
			Vec3 end = clipEndpoint(level, origin, direction);
			Vec3 beam = end.subtract(origin);
			double length = beam.length();
			if (length <= 0.05) {
				hitbox.deactivate();
				continue;
			}
			double yaw = Math.toDegrees(Math.atan2(-direction.x, direction.z));
			double pitch = Math.toDegrees(-Math.asin(Mth.clamp(direction.y, -1.0, 1.0)));
			hitbox.setPosition(origin.add(beam.scale(0.5)));
			hitbox.setSize(new CylinderSize(BEAM_WIDTH / 2.0, length));
			hitbox.setRotation(new Vec3(pitch + 90.0, -yaw, 0.0));
			hitbox.activate();
		}
	}

	@Override
	protected void onRemoved() {
		if (hitboxesCreated && level() instanceof ServerLevel level) {
			for (int id : hitboxIds) {
				if (id != 0) {
					HitboxManager.remove(level, id);
				}
			}
		}
	}
}
