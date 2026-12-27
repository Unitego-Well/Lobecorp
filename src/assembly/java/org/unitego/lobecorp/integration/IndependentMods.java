package org.unitego.lobecorp.integration;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.util.debug.LcDebugUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Blueprint;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Ingredient;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;
import org.unitego.seedoflight.api.animation.MuzzleSpray;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.Remains;
import org.unitego.seedoflight.api.combat.CombatTargeting;
import org.unitego.seedoflight.api.combat.EquipmentDamageEvent;
import org.unitego.seedoflight.api.containment.QueryBlueprintsEvent;
import org.unitego.seedoflight.api.containment.WorkCompletedEvent;
import org.unitego.seedoflight.api.containment.WorkContext;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.unitego.seedoflight.api.debug.DevelopmentLog;
import org.unitego.seedoflight.api.horde.HordeSamplingUtil;
import org.unitego.seedoflight.api.horde.HordeFormation;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public final class IndependentMods extends ModContributions {
	@SubscribeEvent
	public static void setup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> active().configureDebug(LcDebugUtil.snapshot()));
	}

	@Override
	public void reward(ServerLevel level, LivingEntity worker, UUID supervisor, Identifier species,
	                   WorkType type, int positive, int boxes, Consumer<ItemStack> output) {
		var workType = Lobecorp.id(type.name().toLowerCase(Locale.ROOT));
		WorkCompletedEvent.post(new WorkContext(level, worker, supervisor, species, workType, positive, boxes), output);
	}

	@Override
	public Map<Identifier, Blueprint> recipes(ServerLevel level, Identifier species, AbnormalityDefinition definition,
	                                         FacilityResearch research) {
		var unlocked = new LinkedHashMap<Identifier, Blueprint>();
		QueryBlueprintsEvent.lookup(level.getServer(), species).forEach((id, recipe) -> {
			if (!recipe.stage().map(research.archiveStages()::contains).orElseGet(() ->
					research.blueprints().contains(id) || research.canManufacture(definition, id))) return;
			var ingredients = recipe.ingredients().stream().map(material -> new Ingredient(
					() -> BuiltInRegistries.ITEM.getOptional(material.item()).orElseThrow(), material.count())).toList();
			unlocked.put(id, new Blueprint(recipe.energy(), ingredients,
					() -> BuiltInRegistries.ITEM.getOptional(recipe.output()).orElseThrow()));
		});
		return unlocked;
	}

	@Override
	public void configureDebug(Set<LcDebugUtil.Category> categories) {
		var logs = EnumSet.noneOf(DevelopmentLog.class);
		for (var category : categories) {
			logs.add(DevelopmentLog.valueOf(category.name()));
		}
		DevelopmentLog.configure(logs);
	}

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
	public boolean restingRemains(LivingEntity body) {
		return Remains.resting(body);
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
