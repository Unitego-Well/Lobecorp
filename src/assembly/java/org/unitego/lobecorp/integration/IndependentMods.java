package org.unitego.lobecorp.integration;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.seedoflight.api.animation.MuzzleSpray;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.CombatTargeting;
import org.unitego.seedoflight.api.combat.EquipmentDamageEvent;

import org.unitego.seedoflight.api.horde.HordeSamplingUtil;
import org.unitego.seedoflight.api.horde.HordeFormation;

public final class IndependentMods extends ModContributions {
	@Override
	public List<Vec3> muzzleVelocities(Vec3 axis, RandomSource random) {
		return MuzzleSpray.velocities(axis, random);
	}

	@Override
	public List<Vec3> waypoints(String text) {
		return HordeSamplingUtil.waypoints(text);
	}

	@Override
	public boolean withinCorridor(Vec3 observer, double station, Vec3 center, Vec3 forward,
	                              double from, double to, double halfWidth) {
		return HordeSamplingUtil.withinCorridor(observer, station, center, forward, from, to, halfWidth);
	}

	@Override
	public double marchDistance(double elapsed, double speed, double length) {
		return HordeFormation.station(elapsed, speed, length);
	}

	@Override
	public double groundSpeed(float speed, double friction) {
		return HordeSamplingUtil.groundSpeed(speed, friction);
	}

	@Override
	public float mitigate(float amount, double coefficient, double defense) {
		return CombatResources.mitigate(amount, coefficient, defense);
	}

	@Override
	public boolean allied(Entity first, Entity second) {
		return CombatTargeting.isAllied(first, second);
	}

	@Override
	public boolean canHarm(LivingEntity attacker, LivingEntity target) {
		return CombatTargeting.canHarm(attacker, target);
	}

	@Override
	public @Nullable LivingEntity sharedTarget(Mob mob, Predicate<LivingEntity> acceptsTarget) {
		return CombatTargeting.findSharedTarget(mob, acceptsTarget);
	}

	@Override
	public float equipmentDamage(LivingEntity wearer, ItemStack weapon, float amount) {
		return EquipmentDamageEvent.apply(wearer, weapon, amount);
	}
}
