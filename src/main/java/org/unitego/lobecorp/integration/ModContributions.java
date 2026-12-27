package org.unitego.lobecorp.integration;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.util.debug.LcDebugUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class ModContributions {
	private static volatile @Nullable ModContributions active;

	public static @Nullable ModContributions active() {
		return active;
	}

	protected final void install() {
		if (active != null) throw new IllegalStateException("Mod contributions already installed");
		active = this;
	}

	public abstract void reward(ServerLevel level, LivingEntity worker, UUID supervisor, Identifier species,
	                            WorkType type, int positive, int boxes, Consumer<ItemStack> output);

	public abstract Map<Identifier, AbnormalityDefinition.Blueprint> recipes(ServerLevel level, Identifier species,
	                                                                       AbnormalityDefinition definition,
	                                                                       FacilityResearch research);

	public abstract void configureDebug(Set<LcDebugUtil.Category> categories);

	public abstract List<Vec3> muzzleVelocities(Vec3 axis, RandomSource random);

	public abstract List<Vec3> waypoints(String text);

	public abstract boolean withinCorridor(Vec3 observer, double station, Vec3 center, Vec3 forward,
	                                      double from, double to, double halfWidth);

	public abstract double groundSpeed(float speed, double friction);

	public abstract float mitigate(float amount, double coefficient, double defense);

	public abstract boolean allied(Entity first, Entity second);

	public abstract boolean canHarm(LivingEntity attacker, LivingEntity target);

	public abstract @Nullable LivingEntity sharedTarget(Mob mob, Predicate<LivingEntity> acceptsTarget);

	public abstract float equipmentDamage(LivingEntity wearer, ItemStack weapon, float amount);
}
