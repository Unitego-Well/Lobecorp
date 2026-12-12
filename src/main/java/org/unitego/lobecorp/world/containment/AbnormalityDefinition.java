package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.List;
import java.util.EnumMap;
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
	private final Map<Identifier, Blueprint> blueprints;
	private final Optional<Identifier> appearance;
	private final float appearanceScale;
	private final boolean canBreach;
	private final List<AbnormalityTrait> traits;
	private final Optional<ToolBehavior> toolBehavior;
	private final AbnormalityEquipment equipment;

	public AbnormalityDefinition(Optional<Supplier<? extends EntityType<?>>> entityType, DangerLevel dangerLevel,
	                             WorkPreferences workPreferences, int boxCount, int qliphothLimit,
	                             Map<LcDamageType, Float> retaliationDamage, List<ResearchStage> researchStages,
	                             boolean wildEligible) {
		this(entityType, dangerLevel, workPreferences, boxCount, qliphothLimit, retaliationDamage, researchStages,
				wildEligible, Map.of());
	}

	public AbnormalityDefinition(Optional<Supplier<? extends EntityType<?>>> entityType, DangerLevel dangerLevel,
	                             WorkPreferences workPreferences, int boxCount, int qliphothLimit,
	                             Map<LcDamageType, Float> retaliationDamage, List<ResearchStage> researchStages,
	                             boolean wildEligible, Map<Identifier, Blueprint> blueprints) {
		this(entityType, dangerLevel, workPreferences, boxCount, qliphothLimit, retaliationDamage, researchStages,
				wildEligible, blueprints, Optional.empty(), 1F, entityType.isPresent(), List.of(), Optional.empty());
	}

	public AbnormalityDefinition(Optional<Supplier<? extends EntityType<?>>> entityType, DangerLevel dangerLevel,
	                             WorkPreferences workPreferences, int boxCount, int qliphothLimit,
	                             Map<LcDamageType, Float> retaliationDamage, List<ResearchStage> researchStages,
	                             boolean wildEligible, Map<Identifier, Blueprint> blueprints, Optional<Identifier> appearance,
	                             float appearanceScale, boolean canBreach, List<AbnormalityTrait> traits,
	                             Optional<ToolBehavior> toolBehavior) {
		this(entityType, dangerLevel, workPreferences, boxCount, qliphothLimit, retaliationDamage, researchStages,
				wildEligible, blueprints, appearance, appearanceScale, canBreach, traits, toolBehavior, AbnormalityEquipment.EMPTY);
	}

	public AbnormalityDefinition(Optional<Supplier<? extends EntityType<?>>> entityType, DangerLevel dangerLevel,
	                             WorkPreferences workPreferences, int boxCount, int qliphothLimit,
	                             Map<LcDamageType, Float> retaliationDamage, List<ResearchStage> researchStages,
	                             boolean wildEligible, Map<Identifier, Blueprint> blueprints, Optional<Identifier> appearance,
	                             float appearanceScale, boolean canBreach, List<AbnormalityTrait> traits,
	                             Optional<ToolBehavior> toolBehavior, AbnormalityEquipment equipment) {
		if (boxCount <= 0 || qliphothLimit < 0 || wildEligible && entityType.isEmpty()) {
			throw new IllegalArgumentException("Invalid abnormality limits or wild entity type");
		}
		if (!Float.isFinite(appearanceScale) || appearanceScale <= 0 || canBreach && toolBehavior.isPresent()) {
			throw new IllegalArgumentException("Invalid abnormality appearance or breach mode");
		}

		this.entityType = entityType;
		this.dangerLevel = Objects.requireNonNull(dangerLevel);
		this.workPreferences = Objects.requireNonNull(workPreferences);
		this.boxCount = boxCount;
		this.qliphothLimit = qliphothLimit;
		this.retaliationDamage = Map.copyOf(retaliationDamage);
		this.researchStages = List.copyOf(researchStages);
		this.wildEligible = wildEligible;
		this.blueprints = Map.copyOf(blueprints);
		this.appearance = Objects.requireNonNull(appearance);
		this.appearanceScale = appearanceScale;
		this.canBreach = canBreach;
		this.traits = List.copyOf(traits);
		this.toolBehavior = Objects.requireNonNull(toolBehavior);
		this.equipment = Objects.requireNonNull(equipment);
	}

	public AbnormalityEquipment equipment() {
		return equipment;
	}

	public Optional<Identifier> appearance() {
		return appearance;
	}

	public StandInAppearance publicAppearance() {
		return appearance.map(StandInAppearance::fromLegacyAppearance).orElse(StandInAppearance.GENERIC);
	}

	public float appearanceScale() {
		return appearanceScale;
	}

	public boolean canBreach() {
		return canBreach;
	}

	public List<AbnormalityTrait> traits() {
		return traits;
	}

	public Optional<ToolBehavior> toolBehavior() {
		return toolBehavior;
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

	public Map<Identifier, Blueprint> blueprints() {
		return blueprints;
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
		private final Map<ArchiveSection, List<String>> archiveEntries;

		public ResearchStage(Identifier id, long requiredPoints, Set<Identifier> blueprints) {
			this(id, requiredPoints, blueprints, Map.of());
		}

		public ResearchStage(Identifier id, long requiredPoints, Set<Identifier> blueprints,
		                     Map<ArchiveSection, List<String>> archiveEntries) {
			if (requiredPoints < 0) {
				throw new IllegalArgumentException("Research points cannot be negative");
			}

			this.id = Objects.requireNonNull(id);
			this.requiredPoints = requiredPoints;
			this.blueprints = Set.copyOf(blueprints);
			var entries = new EnumMap<ArchiveSection, List<String>>(ArchiveSection.class);
			archiveEntries.forEach((section, keys) -> entries.put(section, List.copyOf(keys)));
			this.archiveEntries = Map.copyOf(entries);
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

		public Map<ArchiveSection, List<String>> archiveEntries() {
			return archiveEntries;
		}
	}

	public enum ArchiveSection {
		NAME, PREFERENCES, MANAGEMENT, BREACH, BLUEPRINTS
	}

	public static class Blueprint {
		private final long energyCost;
		private final List<Ingredient> ingredients;
		private final Supplier<? extends Item> output;

		public Blueprint(long energyCost, List<Ingredient> ingredients, Supplier<? extends Item> output) {
			if (energyCost <= 0) {
				throw new IllegalArgumentException("Blueprint energy cost must be positive");
			}
			this.energyCost = energyCost;
			this.ingredients = List.copyOf(ingredients);
			this.output = Objects.requireNonNull(output);
		}

		public long energyCost() {
			return energyCost;
		}

		public List<Ingredient> ingredients() {
			return ingredients;
		}

		public Item output() {
			return output.get();
		}
	}

	public static class Ingredient {
		private final Supplier<? extends Item> item;
		private final int count;

		public Ingredient(Supplier<? extends Item> item, int count) {
			if (count <= 0) {
				throw new IllegalArgumentException("Blueprint material count must be positive");
			}
			this.item = Objects.requireNonNull(item);
			this.count = count;
		}

		public Item item() {
			return item.get();
		}

		public int count() {
			return count;
		}
	}
}
