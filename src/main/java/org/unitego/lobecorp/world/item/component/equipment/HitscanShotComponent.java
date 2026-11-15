package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.WeaponShotEffect;
import org.unitego.lobecorp.world.item.equipment.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.Optional;
import java.util.function.Supplier;

public record HitscanShotComponent(boolean pierce,
                                   Optional<Supplier<SimpleParticleType>> impactParticle) implements IWeaponShot {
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
	public void shoot(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand, WeaponAttackPlan plan) {
		var origin = owner.getEyePosition();
		var end = origin.add(owner.getLookAngle().scale(weapon.attackDefinition().range()));
		end = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		var particlePosition = impactParticle.map(_ -> impactPosition(level, owner, weapon.attackDefinition().range()));
		for (float damage : plan.damage()) {
			WeaponShotEffect.segment(level, owner, weapon, origin, end, damage, pierce, 1, plan.channels(), null);
		}
		if (impactParticle.isPresent()) {
			var position = particlePosition.orElseThrow();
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
