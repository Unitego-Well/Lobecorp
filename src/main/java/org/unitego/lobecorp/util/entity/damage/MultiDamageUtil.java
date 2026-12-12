package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MultiDamageUtil {
	private static final List<LcDamageType> COLOR_ORDER = List.of(
			LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL);

	public static List<Part> parts(List<LcDamageType> colors, float amount) {
		if (colors.isEmpty()) {
			return List.of(new Part(null, amount));
		}

		return new LinkedHashSet<>(colors).stream().map(color -> new Part(color, amount)).toList();
	}

	public static List<Part> parts(Map<LcDamageType, Float> amounts) {
		var result = new ArrayList<Part>();
		for (var color : COLOR_ORDER) {
			float amount = amounts.getOrDefault(color, 0F);
			if (Float.isFinite(amount) && amount > 0F) {
				result.add(new Part(color, amount));
			}
		}

		return result;
	}

	public static void color(DamageSource source, @Nullable LcDamageType color) {
		for (var candidate : COLOR_ORDER) {
			source.lobecorp$removeLcDamageType(candidate);
		}
		if (color != null) {
			source.lobecorp$addLcDamageType(color);
		}
	}

	public static boolean dispatch(ServerLevel level, LivingEntity target, DamageSource source, List<Part> parts) {
		return dispatch(level, target, source, parts, false);
	}

	public static boolean dispatch(ServerLevel level, LivingEntity target, DamageSource source, List<Part> parts,
	                               boolean alreadyDifficultyScaled) {
		return dispatch(level, target, source, null, parts, alreadyDifficultyScaled);
	}

	public static boolean dispatchRegistered(ServerLevel level, LivingEntity target, SourceFactory factory,
	                                         List<Part> parts, boolean alreadyDifficultyScaled) {
		return dispatch(level, target, null, factory, parts, alreadyDifficultyScaled);
	}

	private static boolean dispatch(ServerLevel level, LivingEntity target, @Nullable DamageSource template,
	                                @Nullable SourceFactory factory, List<Part> parts, boolean alreadyDifficultyScaled) {
		if (parts.isEmpty() || !canHit(level, target)) {
			return false;
		}

		var batch = new Batch(level, parts.subList(1, parts.size()), alreadyDifficultyScaled, alreadyDifficultyScaled, factory);
		var source = batch.createSource(template, parts.getFirst().color());
		var hit = DamageParticleHitContext.resolve(target, template == null ? source : template);
		boolean primary = hurt(level, target, source, hit, parts.getFirst().amount(), batch, false);
		return primary || batch.hasFollowUpSucceeded();
	}

	public static void followUp(LivingEntity target, DamageSource source) {
		var batch = source.lobecorp$getDamageBatch();
		if (batch == null || source.lobecorp$isAdditionalDamage()) {
			return;
		}

		var remaining = batch.takeRemaining();
		if (remaining.isEmpty() || !canHit(batch.level, target)) {
			return;
		}

		var hit = DamageParticleHitContext.resolve(target, source);
		for (var part : remaining) {
			if (!canHit(batch.level, target)) {
				break;
			}

			var additional = batch.createSource(source, part.color());
			batch.followUpSucceeded |= hurt(batch.level, target, additional, hit, part.amount(), batch, true);
		}
	}

	public static boolean mergeFollowUp(DamageSource source, boolean primary) {
		var batch = source.lobecorp$getDamageBatch();
		return primary || batch != null && batch.hasFollowUpSucceeded();
	}

	public static boolean skipsDifficultyScaling(DamageSource source) {
		var batch = source.lobecorp$getDamageBatch();
		return batch != null && (batch.primaryDifficultyScaled
				|| source.lobecorp$isAdditionalDamage() && batch.alreadyDifficultyScaled);
	}

	private static boolean canHit(ServerLevel level, LivingEntity target) {
		return target.isAlive() && !target.isRemoved() && target.level() == level;
	}

	private static boolean hurt(ServerLevel level, LivingEntity target, DamageSource source,
	                            DamageParticleHitContext.Hit hit, float amount, Batch batch, boolean additional) {
		source.lobecorp$setDamageBatch(batch, additional);
		if (additional) {
			source.lobecorp$add(DamageTypeTags.BYPASSES_COOLDOWN);
			source.lobecorp$add(DamageTypeTags.NO_KNOCKBACK);
			source.lobecorp$add(DamageTypeTags.AVOIDS_GUARDIAN_THORNS);
		}

		try (var ignored = DamageParticleHitContext.at(target, source, hit.position(), hit.melee())) {
			return target.hurtServer(level, source, amount);
		} finally {
			source.lobecorp$setDamageBatch(null, false);
		}
	}

	@FunctionalInterface
	public interface SourceFactory {
		DamageSource create(@Nullable LcDamageType color);
	}

	public static final class Part {
		private final @Nullable LcDamageType color;
		private final float amount;

		public Part(@Nullable LcDamageType color, float amount) {
			this.color = color;
			this.amount = amount;
		}

		public @Nullable LcDamageType color() {
			return color;
		}

		public float amount() {
			return amount;
		}
	}

	public static final class Batch {
		private final ServerLevel level;
		private final boolean alreadyDifficultyScaled;
		private final boolean primaryDifficultyScaled;
		private final @Nullable SourceFactory factory;
		private List<Part> remaining;
		private boolean shieldWorn;
		private boolean followUpSucceeded;

		public Batch(ServerLevel level, List<Part> remaining) {
			this(level, remaining, false);
		}

		public Batch(ServerLevel level, List<Part> remaining, boolean alreadyDifficultyScaled) {
			this(level, remaining, alreadyDifficultyScaled, false, null);
		}

		private Batch(ServerLevel level, List<Part> remaining, boolean alreadyDifficultyScaled,
		              boolean primaryDifficultyScaled, @Nullable SourceFactory factory) {
			this.level = level;
			this.remaining = List.copyOf(remaining);
			this.alreadyDifficultyScaled = alreadyDifficultyScaled;
			this.primaryDifficultyScaled = primaryDifficultyScaled;
			this.factory = factory;
		}

		private DamageSource createSource(@Nullable DamageSource template, @Nullable LcDamageType damageColor) {
			if (factory != null) {
				return factory.create(damageColor);
			}
			var source = Objects.requireNonNull(template).lobecorp$copyDamageSource();
			color(source, damageColor);
			return source;
		}

		public boolean hasFollowUpSucceeded() {
			return followUpSucceeded;
		}
		public List<Part> takeRemaining() {
			var parts = remaining;
			remaining = List.of();
			return parts;
		}

		public int shieldDamage(int amount) {
			if (amount <= 0 || shieldWorn) {
				return 0;
			}

			shieldWorn = true;
			return amount;
		}
	}
}
