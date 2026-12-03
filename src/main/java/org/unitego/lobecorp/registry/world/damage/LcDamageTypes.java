package org.unitego.lobecorp.registry.world.damage;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.List;

public interface LcDamageTypes {
	ResourceKey<DamageType> MAGIC_STAR = ResourceKey.create(Registries.DAMAGE_TYPE, Lobecorp.id("magic_star"));
	ResourceKey<DamageType> SOUL_COMPENSATION = ResourceKey.create(Registries.DAMAGE_TYPE, Lobecorp.id("soul_compensation"));
	ResourceKey<DamageType> IMPLICIT_RED_SKILL = key("implicit_red_skill");
	ResourceKey<DamageType> PLAYER_SKILL_PHYSICS = key("player_skill_physics");
	ResourceKey<DamageType> PLAYER_SKILL_EROSION = key("player_skill_erosion");
	ResourceKey<DamageType> CONTINUOUS_DAMAGE = key("continuous_damage");
	Colored SKILL = new Colored("skill");
	Colored WEAPON_STAR = new Colored("weapon_star");
	Colored THROWN_STAR = new Colored("thrown_star");
	Colored CONTINUOUS = new Colored("continuous_damage");
	Colored WORK_RETALIATION = new Colored("work_retaliation");
	Colored UNOWNED_WORK_RETALIATION = new Colored("unowned_work_retaliation");

	static void bootstrap(BootstrapContext<DamageType> context) {
		context.register(MAGIC_STAR, new DamageType("lobecorp.magic_star", DamageScaling.NEVER, 0.0F));
		context.register(SOUL_COMPENSATION, new DamageType("lobecorp.soul_compensation", DamageScaling.NEVER, 0.0F));
		context.register(IMPLICIT_RED_SKILL, new DamageType("mob", 0.1F));
		context.register(PLAYER_SKILL_PHYSICS, new DamageType("player", 0.1F));
		context.register(PLAYER_SKILL_EROSION, new DamageType("player", 0.1F));
		context.register(CONTINUOUS_DAMAGE, new DamageType("lobecorp.continuous_damage", 0.0F));
		SKILL.register(context, "mob", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.1F);
		WEAPON_STAR.register(context, "lobecorp.magic_star", DamageScaling.NEVER, 0.0F);
		THROWN_STAR.register(context, "thrown", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.1F);
		CONTINUOUS.register(context, "lobecorp.continuous_damage", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.0F);
		WORK_RETALIATION.register(context, "mob", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.1F);
		UNOWNED_WORK_RETALIATION.register(context, "lobecorp.work_retaliation", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.0F);
	}

	static DamageSource source(ServerLevel level, ResourceKey<DamageType> key, @Nullable Entity direct, @Nullable Entity owner) {
		return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(key), direct, owner);
	}

	private static ResourceKey<DamageType> key(String path) {
		return ResourceKey.create(Registries.DAMAGE_TYPE, Lobecorp.id(path));
	}

	final class Colored {
		private final ResourceKey<DamageType> physics;
		private final ResourceKey<DamageType> spirit;
		private final ResourceKey<DamageType> erosion;
		private final ResourceKey<DamageType> soul;

		private Colored(String path) {
			physics = LcDamageTypes.key(path + "_physics");
			spirit = LcDamageTypes.key(path + "_spirit");
			erosion = LcDamageTypes.key(path + "_erosion");
			soul = LcDamageTypes.key(path + "_the_soul");
		}

		public ResourceKey<DamageType> key(@Nullable LcDamageType color) {
			return switch (color) {
				case null -> physics;
				case PHYSICS -> physics;
				case SPIRIT -> spirit;
				case EROSION -> erosion;
				case THE_SOUL -> soul;
			};
		}

		public List<ResourceKey<DamageType>> keys() {
			return List.of(physics, spirit, erosion, soul);
		}

		private void register(BootstrapContext<DamageType> context, String message, DamageScaling scaling, float exhaustion) {
			for (var key : keys()) {
				context.register(key, new DamageType(message, scaling, exhaustion));
			}
		}
	}
}
