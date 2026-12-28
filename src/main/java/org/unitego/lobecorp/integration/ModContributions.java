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


public abstract class ModContributions {
	private static final ModContributions ACTIVE = new IndependentMods();

	public static ModContributions active() {
		return ACTIVE;
	}

	public abstract List<Vec3> muzzleVelocities(Vec3 axis, RandomSource random);

	public abstract List<Vec3> waypoints(String text);

	public abstract boolean withinCorridor(Vec3 observer, double station, Vec3 center, Vec3 forward,
	                                      double from, double to, double halfWidth);

	/// 共用有限行军路线的潮头和潮尾时钟。
	public abstract double marchDistance(double elapsed, double speed, double length);

	public abstract double groundSpeed(float speed, double friction);

	/// 由光之种判定服务端遗骸本刻是否可跳过移动。
	public abstract float mitigate(float amount, double coefficient, double defense);

	public abstract boolean allied(Entity first, Entity second);

	public abstract boolean canHarm(LivingEntity attacker, LivingEntity target);

	public abstract @Nullable LivingEntity sharedTarget(Mob mob, Predicate<LivingEntity> acceptsTarget);

	public abstract float equipmentDamage(LivingEntity wearer, ItemStack weapon, float amount);
}
