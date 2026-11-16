package org.unitego.lobecorp.world.entity.ordeal.violet.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.registry.animation.VioletOrdealAnimationDefinitions;
import org.unitego.lobecorp.registry.world.virtualentity.VioletVirtualEntityTypes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.skill.effect.VioletDamageEffects;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

@SuppressWarnings("resource")
public class FruitBullet extends DynamicVirtualEntity {
	private static final float DAMAGE = 8;
	private static final double SPEED = 0.6;
	/// 合并原投射物基础重力与额外下坠，单位为格／tick²。
	private static final double GRAVITY = (0.03 + 0.0005) * 0.98;
	/// 原版空气阻力与果实附加阻力合成后的每 tick 速度保留比例。
	private static final double AIR_DRAG = 0.99 * 0.98;
	private static final double WATER_DRAG = 0.8 * 0.98;
	private static final double COLLISION_RADIUS = 0.2;
	private static final int LIFETIME_TICKS = 160;
	private @Nullable LcAnimationInstance animation;

	public FruitBullet(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public FruitBullet(ServerLevel level, FruitOfUnderstanding owner, Vec3 position, Vec3 direction) {
		this(VioletVirtualEntityTypes.FRUIT_BULLET.get(), level);
		setSource(owner);
		setPosition(position);
		setVelocity(direction.scale(SPEED));
		setLifetime(LIFETIME_TICKS);
	}

	@Override
	protected void onAdded() {
		if (level() instanceof ServerLevel server) {
			animation = LcServerAnimations.play(server, this, VioletOrdealAnimationDefinitions.FRUIT_BULLET);
			if (animation != null) {
				setModel(animation.id(), VioletOrdealAnimationDefinitions.BULLET_TEXTURE);
			}
		}
	}

	@Override
	protected void onRemoved() {
		if (animation != null) {
			animation.stop();
			animation = null;
		}
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel level) || !(source() instanceof LivingEntity owner)) {
			return;
		}

		var start = position();
		var end = start.add(velocity());
		var destination = BlockPos.containing(end);
		if (!level.hasChunk(SectionPos.blockToSectionCoord(destination.getX()),
				SectionPos.blockToSectionCoord(destination.getZ()))) {
			remove();
			return;
		}

		var block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		var clipped = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
		var hit = ProjectileUtil.getEntityHitResult(owner, start, clipped,
				new AABB(start, clipped).inflate(COLLISION_RADIUS),
				target -> target instanceof LivingEntity && CombatUtil.canTarget(owner, target), start.distanceToSqr(clipped));
		if (hit != null) {
			var template = new HitboxTemplate(new SphereSize(COLLISION_RADIUS), target -> target == hit.getEntity(),
					context -> context.target() instanceof LivingEntity target && VioletDamageEffects.damage(owner, target, DAMAGE));
			var hitbox = HitboxManager.create(template, level, hit.getLocation(), 1);
			hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
			hitbox.activate();
			remove();
			return;
		}

		if (block.getType() != HitResult.Type.MISS) {
			remove();
			return;
		}

		var velocity = velocity();
		var rotation = new Quaternionf().rotationYXZ((float) Math.atan2(velocity.x, velocity.z),
				(float) -Math.atan2(velocity.y, velocity.horizontalDistance()), 0);
		applyTransform(new LcTransform(end, rotation, new Vec3(1, 1, 1)));
		double drag = level.getFluidState(BlockPos.containing(start)).is(FluidTags.WATER) ? WATER_DRAG : AIR_DRAG;
		setVelocity(velocity.scale(drag).add(0, -GRAVITY, 0));
	}
}
