package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public class AbnormalityDefinition {
	private final Optional<Supplier<? extends EntityType<?>>> entityType;
	private final DangerLevel dangerLevel;
	private final WorkPreferences workPreferences;
	private final int boxCount;
	private final int qliphothLimit;
	private final Map<LcDamageType, Float> retaliationDamage;
	private final List<ResearchStage> researchStages;
	private final boolean wildEligible;

	public AbnormalityDefinition(Optional<Supplier<? extends EntityType<?>>> entityType, DangerLevel dangerLevel,
	                             WorkPreferences workPreferences, int boxCount, int qliphothLimit,
	                             Map<LcDamageType, Float> retaliationDamage, List<ResearchStage> researchStages,
	                             boolean wildEligible) {
		if (boxCount <= 0 || qliphothLimit < 0 || wildEligible && entityType.isEmpty()) {
			throw new IllegalArgumentException("Invalid abnormality limits or wild entity type");
		}

		this.entityType = entityType;
		this.dangerLevel = Objects.requireNonNull(dangerLevel);
		this.workPreferences = Objects.requireNonNull(workPreferences);
		this.boxCount = boxCount;
		this.qliphothLimit = qliphothLimit;
		this.retaliationDamage = Map.copyOf(retaliationDamage);
		this.researchStages = List.copyOf(researchStages);
		this.wildEligible = wildEligible;
	}

	public Optional<Supplier<? extends EntityType<?>>> entityType() {
		return entityType;
	}

	public DangerLevel dangerLevel() {
		return dangerLevel;
	}

	public WorkPreferences workPreferences() {
		return workPreferences;
	}

	public int boxCount() {
		return boxCount;
	}

	public int qliphothLimit() {
		return qliphothLimit;
	}

	public Map<LcDamageType, Float> retaliationDamage() {
		return retaliationDamage;
	}

	public List<ResearchStage> researchStages() {
		return researchStages;
	}

	public boolean wildEligible() {
		return wildEligible;
	}

	public static class WorkPreferences {
		private final Map<WorkType, Double> baseChances;

		public WorkPreferences(double instinct, double insight, double attachment, double repression) {
			baseChances = Map.of(WorkType.INSTINCT, instinct, WorkType.INSIGHT, insight,
					WorkType.ATTACHMENT, attachment, WorkType.REPRESSION, repression);
			if (baseChances.values().stream().anyMatch(chance -> !Double.isFinite(chance) || chance < 0 || chance > 1)) {
				throw new IllegalArgumentException("Work chances must be between zero and one");
			}
		}

		public double baseChance(WorkType type) {
			return baseChances.get(type);
		}
	}

	public static class ResearchStage {
		private final Identifier id;
		private final long requiredPoints;
		private final Set<Identifier> blueprints;

		public ResearchStage(Identifier id, long requiredPoints, Set<Identifier> blueprints) {
			if (requiredPoints < 0) {
				throw new IllegalArgumentException("Research points cannot be negative");
			}

			this.id = Objects.requireNonNull(id);
			this.requiredPoints = requiredPoints;
			this.blueprints = Set.copyOf(blueprints);
		}

		public Identifier id() {
			return id;
		}

		public long requiredPoints() {
			return requiredPoints;
		}

		public Set<Identifier> blueprints() {
			return blueprints;
		}
	}
}
