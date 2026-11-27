package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponShotEffect;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxGeometry;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxSweep;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public record HitscanShotComponent(boolean pierce,
                                   Optional<Supplier<SimpleParticleType>> impactParticle, double hitRadius) implements IWeaponShot.WithSource {
	public HitscanShotComponent {
		if (!Double.isFinite(hitRadius) || hitRadius < 0) {
			throw new IllegalArgumentException("Invalid hitscan radius");
		}
	}

	public HitscanShotComponent(boolean pierce, Optional<Supplier<SimpleParticleType>> impactParticle) {
		this(pierce, impactParticle, 0);
	}

	public HitscanShotComponent(boolean pierce, double hitRadius, Supplier<SimpleParticleType> impactParticle) {
		this(pierce, Optional.of(impactParticle), hitRadius);
	}

	public HitscanShotComponent(boolean pierce) {
		this(pierce, Optional.empty());
	}

	public HitscanShotComponent(boolean pierce, Supplier<SimpleParticleType> impactParticle) {
		this(pierce, Optional.of(impactParticle));
	}

	private static Vec3 impactPosition(ServerLevel level, LivingEntity owner, double range) {
		var origin = owner.getEyePosition(1.0F);
		var direction = owner.getViewVector(1.0F).scale(range);
		var end = origin.add(direction);
		end = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		direction = end.subtract(origin);
		var hit = ProjectileUtil.getEntityHitResult(owner, origin, end,
				owner.getBoundingBox().expandTowards(direction).inflate(1.0),
				entity -> !entity.isSpectator() && entity.isPickable(), range * range);
		if (hit != null && hit.getEntity().isAlive() && !hit.getEntity().getUUID().equals(owner.getUUID())) {
			return hit.getLocation();
		}

		return level.clip(new ClipContext(origin, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, owner)).getLocation();
	}

	@Override
	public void shootFrom(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                      ItemStack sourceStack, WeaponAttackPlan plan) {
		var origin = owner.getEyePosition();
		var end = origin.add(owner.getLookAngle().scale(weapon.attackDefinition().range()));
		end = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		var stack = sourceStack.copy();
		if (hitRadius > 0) {
			shootLocked(level, owner, weapon, stack, plan, origin, end);
			return;
		}

		var particlePosition = impactParticle.map(_ -> impactPosition(level, owner, weapon.attackDefinition().range()));
		for (float damage : plan.damage()) {
			WeaponShotEffect.segment(level, owner, weapon, origin, end, damage, pierce, 1, plan.channels(), null,
					stack);
		}
		particlePosition.ifPresent(position -> showImpact(level, owner, position));
	}

	private void shootLocked(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, ItemStack stack,
	                         WeaponAttackPlan plan, Vec3 origin, Vec3 end) {
		var size = new SphereSize(hitRadius);
		var sweep = HitboxSweep.prepare(new HitboxGeometry.Pose(size, origin, Vec3.ZERO),
				new HitboxGeometry.Pose(size, end, Vec3.ZERO), List.of(), false);
		var hits = new ArrayList<EntityHitResult>();
		for (var target : level.getEntitiesOfClass(LivingEntity.class, sweep.bounds(),
				entity -> EgoWeaponUtil.accepts(owner, entity, weapon))) {
			var contact = sweep.contact(target.getBoundingBox());
			if (contact != null && level.clip(new ClipContext(origin, contact, ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS) {
				hits.add(new EntityHitResult(target, contact));
			}
		}

		hits.sort(Comparator.comparingDouble(hit -> origin.distanceToSqr(hit.getLocation())));
		for (var hit : hits) {
			var target = (LivingEntity) hit.getEntity();
			for (float damage : plan.damage()) {
				EgoWeaponUtil.damageAt(owner, target, weapon, damage, true, plan.channels(), stack, hit.getLocation());
			}

			if (!pierce) {
				break;
			}
		}

		showImpact(level, owner, hits.isEmpty() ? end : hits.getFirst().getLocation());
	}

	private void showImpact(ServerLevel level, LivingEntity owner, Vec3 position) {
		if (impactParticle.isPresent()) {
			var particle = impactParticle.get().get();
			var random = owner.getRandom();
			int count = Math.max(3, (int) (5 * random.nextFloat()));
			for (int index = 0; index < count; index++) {
				level.sendParticles(particle, position.x, position.y, position.z, 1,
						random.nextFloat() * 0.25, random.nextFloat() * 0.25, random.nextFloat() * 0.25, 0.0);
			}
		}
	}

}
