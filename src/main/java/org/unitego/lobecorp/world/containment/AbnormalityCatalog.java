package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.data.loading.DatagenModLoader;
import org.jspecify.annotations.Nullable;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.ToolBehavior.Mode;
import org.unitego.lobecorp.world.containment.ToolBehavior.Effect;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ArchiveSection;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Blueprint;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Ingredient;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ResearchStage;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public final class AbnormalityCatalog {
	public static final String RESOURCE = "/data/ego_abnormalities/catalog/abnormalities.json";

	private final List<Entry> entries;

	private AbnormalityCatalog(List<Entry> entries) {
		this.entries = List.copyOf(entries);
	}

	private static final class BuiltIn {
		private static final AbnormalityCatalog CATALOG = load();
	}

	public static AbnormalityCatalog builtIn() {
		return DatagenModLoader.isRunningDataGen() ? defined() : BuiltIn.CATALOG;
	}

	private static AbnormalityCatalog load() {
		var stream = AbnormalityCatalog.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			throw new IllegalStateException("Missing abnormality catalog " + RESOURCE);
		}
		try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			return read(reader);
		} catch (IOException exception) {
			throw new IllegalStateException("Cannot read abnormality catalog " + RESOURCE, exception);
		}
	}

	public static AbnormalityCatalog defined() {
		return read(AbnormalityCatalogEntries.createJson());
	}

	public static AbnormalityCatalog read(Reader reader) {
		return read(JsonParser.parseReader(reader).getAsJsonObject());
	}

	public static AbnormalityCatalog read(JsonObject root) {
		if (integer(root, "schema_version", 1) != 1) {
			throw new IllegalArgumentException("Unsupported abnormality catalog schema");
		}
		var entries = new ArrayList<Entry>();
		for (var value : root.getAsJsonArray("entries")) {
			entries.add(new Entry(value.getAsJsonObject()));
		}
		return new AbnormalityCatalog(entries);
	}

	public List<Entry> entries() {
		return entries;
	}

	public Validation validate(Set<String> expected) {
		return validate(expected, true);
	}

	public Validation validateStructure(Set<String> expected) {
		return validate(expected, false);
	}

	private Validation validate(Set<String> expected, boolean checkRegistries) {
		var actual = new LinkedHashSet<String>();
		var duplicate = new LinkedHashSet<String>();
		var links = new LinkedHashSet<String>();
		var equipment = new LinkedHashSet<String>();
		var tools = new LinkedHashSet<String>();
		var names = new LinkedHashSet<String>();
		var definitions = new LinkedHashSet<String>();
		var nativeEntities = new LinkedHashSet<Identifier>();
		var nativeIndex = new LinkedHashMap<EntityType<?>, ResourceKey<AbnormalityDefinition>>();
		for (var entry : entries) {
			if (!actual.add(entry.id)) {
				duplicate.add(entry.id);
			}
		}
		for (var entry : entries) {
			entry.parentId.ifPresent(parent -> {
				if (parent.equals(entry.id) || !actual.contains(parent)) {
					links.add(entry.id + "/parent_id/" + parent);
				}
			});
			entry.linkedIds.stream().filter(link -> !actual.contains(link) || link.equals(entry.id))
					.forEach(link -> links.add(entry.id + "/linked_ids/" + link));
			if (checkRegistries) {
				entry.equipment.invalidItems().forEach(id -> equipment.add(entry.id + "/" + id));
			}
			if (entry.english.isBlank()) {
				names.add(entry.id + "/en_us");
			}
			if (entry.chinese.isBlank()) {
				names.add(entry.id + "/zh_cn");
			}
			if (entry.toolEnglish.isPresent() != entry.toolChinese.isPresent()) {
				names.add(entry.id + "/tool/" + (entry.toolEnglish.isEmpty() ? "en_us" : "zh_cn"));
			}
			if (entry.disguiseEnglish.isPresent() != entry.disguiseChinese.isPresent()) {
				names.add(entry.id + "/disguise/" + (entry.disguiseEnglish.isEmpty() ? "en_us" : "zh_cn"));
			}
			if (!entry.validTool()) {
				tools.add(entry.id);
			}
			if (entry.kind == null || entry.source.isBlank() || entry.traitIds.stream().anyMatch(id -> !id.equals("heal_worker"))) {
				definitions.add(entry.id);
			}
			entry.validateResearch(checkRegistries, definitions);
			entry.nativeEntity.ifPresent(id -> {
				boolean first = nativeEntities.add(id);
				if (!first) {
					definitions.add(entry.id);
				} else if (checkRegistries) {
					var type = eligibleNative(id).orElse(null);
					if (type == null) {
						definitions.add(entry.id);
					} else {
						nativeIndex.put(type, ResourceKey.create(LcRegistrieKeys.ABNORMALITY, CatalogTypes.id(entry.id)));
					}
				}
			});
		}
		return new Validation(difference(expected, actual), difference(actual, expected), duplicate, links, equipment,
				tools, names, definitions, nativeIndex);
	}

	private static Set<String> difference(Set<String> left, Set<String> right) {
		var difference = new LinkedHashSet<>(left);
		difference.removeAll(right);
		return difference;
	}

	private static Optional<EntityType<?>> eligibleNative(Identifier id) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
				.filter(type -> type.getCategory() != MobCategory.MISC)
				.filter(type -> !id.equals(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.getId()))
				.filter(type -> AbnormalitieEntityTypes.REGISTER.getEntries().stream().anyMatch(entry -> entry.getId().equals(id)));
	}

	private static JsonObject object(JsonObject parent, String key) {
		var child = parent.get(key);
		return child == null || child.isJsonNull() ? new JsonObject() : child.getAsJsonObject();
	}

	private static String text(JsonObject parent, String key, String fallback) {
		var child = parent.get(key);
		return child == null || child.isJsonNull() ? fallback : child.getAsString();
	}

	private static Optional<String> optionalText(JsonObject parent, String key) {
		return Optional.of(text(parent, key, "")).filter(value -> !value.isBlank());
	}

	private static Number number(JsonObject parent, String key, Number fallback) {
		var child = parent.get(key);
		return child == null || child.isJsonNull() ? fallback : child.getAsNumber();
	}

	private static BigDecimal exactNumber(JsonObject parent, String key, long fallback) {
		var child = parent.get(key);
		if (child == null) {
			return BigDecimal.valueOf(fallback);
		}
		if (!child.isJsonPrimitive() || !child.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("Expected an integer for " + key);
		}
		return child.getAsBigDecimal();
	}

	private static int integer(JsonObject parent, String key, int fallback) {
		try {
			return exactNumber(parent, key, fallback).intValueExact();
		} catch (ArithmeticException | NumberFormatException exception) {
			throw new IllegalArgumentException("Invalid integer for " + key, exception);
		}
	}

	private static long longInteger(JsonObject parent, String key, long fallback) {
		try {
			return exactNumber(parent, key, fallback).longValueExact();
		} catch (ArithmeticException | NumberFormatException exception) {
			throw new IllegalArgumentException("Invalid integer for " + key, exception);
		}
	}

	private static boolean flag(JsonObject parent, String key) {
		return parent.has(key) && parent.get(key).getAsBoolean();
	}

	private static List<String> strings(JsonObject parent, String key) {
		if (!parent.has(key)) {
			return List.of();
		}
		var contents = new ArrayList<String>();
		for (JsonElement child : parent.getAsJsonArray(key)) {
			contents.add(child.getAsString());
		}
		return List.copyOf(contents);
	}

	private static List<Identifier> ids(JsonObject parent, String key) {
		return strings(parent, key).stream().map(Identifier::parse).toList();
	}

	private static <T extends Enum<T>> @Nullable T enumValue(Class<T> type, String value) {
		try {
			return Enum.valueOf(type, value);
		} catch (IllegalArgumentException exception) {
			return null;
		}
	}

	public enum Kind {
		MANAGEMENT, TOOL, BOSS, SPECIAL
	}

	public static final class Entry {
		private final String id;
		private final Optional<String> code;
		private final Optional<String> parentId;
		private final String source;
		private final String english;
		private final String chinese;
		private final Optional<String> toolEnglish;
		private final Optional<String> toolChinese;
		private final Optional<String> disguiseEnglish;
		private final Optional<String> disguiseChinese;
		private final DangerLevel danger;
		private final @Nullable Kind kind;
		private final Optional<Identifier> nativeEntity;
		private final Optional<Identifier> appearance;
		private final float scale;
		private final boolean escapable;
		private final boolean wildEligible;
		private final int boxes;
		private final int counter;
		private final long revealPoints;
		private final AbnormalityDefinition.WorkPreferences preferences;
		private final Map<LcDamageType, Float> retaliation;
		private final List<String> traitIds;
		private final List<String> linkedIds;
		private final boolean hasTool;
		private final @Nullable Mode mode;
		private final @Nullable Effect effect;
		private final long duration;
		private final @Nullable Identifier stateTag;
		private final float healing;
		private final AbnormalityEquipment equipment;
		private final List<ResearchStage> researchStages;
		private final Map<Identifier, Blueprint> blueprints;
		private final Set<Identifier> blueprintItems;

		private Entry(JsonObject value) {
			id = CatalogTypes.id(value.get("id").getAsString()).getPath();
			code = optionalText(value, "code");
			parentId = optionalText(value, "parent_id");
			source = text(value, "source", "");
			var names = object(value, "names");
			english = text(names, "en_us", "");
			chinese = text(names, "zh_cn", "");
			var toolNames = object(names, "tool");
			toolEnglish = optionalText(toolNames, "en_us");
			toolChinese = optionalText(toolNames, "zh_cn");
			var disguise = object(names, "disguise");
			disguiseEnglish = optionalText(disguise, "en_us");
			disguiseChinese = optionalText(disguise, "zh_cn");
			danger = DangerLevel.valueOf(value.get("danger_level").getAsString());
			kind = enumValue(Kind.class, text(value, "kind", "MANAGEMENT"));
			nativeEntity = optionalText(value, "native_entity").map(Identifier::parse);
			var visual = object(value, "stand_in");
			appearance = optionalText(visual, "entity_type").map(Identifier::parse);
			scale = number(visual, "scale", 1).floatValue();
			escapable = flag(value, "escapable");
			wildEligible = flag(value, "wild_eligible");
			var work = object(value, "work");
			boxes = integer(work, "boxes", 1);
			counter = integer(work, "counter", 0);
			revealPoints = longInteger(work, "reveal_points", 1);
			var chances = object(work, "preferences");
			preferences = new AbnormalityDefinition.WorkPreferences(number(chances, "instinct", 0).doubleValue(),
					number(chances, "insight", 0).doubleValue(), number(chances, "attachment", 0).doubleValue(),
					number(chances, "repression", 0).doubleValue());
			var hits = new EnumMap<LcDamageType, Float>(LcDamageType.class);
			var damage = object(work, "retaliation");
			for (var color : LcDamageType.values()) {
				float amount = number(damage, color.name().toLowerCase(Locale.ROOT), 0).floatValue();
				if (!Float.isFinite(amount) || amount < 0) {
					throw new IllegalArgumentException("Invalid retaliation for " + id + "/" + color);
				}
				if (amount > 0) {
					hits.put(color, amount);
				}
			}
			retaliation = Map.copyOf(hits);
			traitIds = strings(value, "traits");
			linkedIds = strings(value, "linked_ids");
			hasTool = value.has("tool") && !value.get("tool").isJsonNull();
			var tool = object(value, "tool");
			mode = enumValue(Mode.class, text(tool, "mode", ""));
			effect = enumValue(Effect.class, text(tool, "effect", Effect.NONE.name()));
			duration = longInteger(tool, "duration_ticks", 0);
			stateTag = optionalText(tool, "state_tag").map(Identifier::parse).orElse(null);
			healing = number(tool, "heal", 0).floatValue();
			var loot = object(value, "equipment");
			equipment = new AbnormalityEquipment(ids(loot, "weapons"),
					ids(loot, "armor_suits"), ids(loot, "curios"));
			researchStages = readResearch(value);
			var items = new LinkedHashSet<Identifier>();
			blueprints = readBlueprints(value, items);
			blueprintItems = Set.copyOf(items);
			if (!Float.isFinite(scale) || scale <= 0 || boxes <= 0 || counter < 0 || revealPoints < 0) {
				throw new IllegalArgumentException("Invalid abnormality values for " + id);
			}
		}

		public String id() { return id; }
		public Optional<String> code() { return code; }
		public Optional<String> parentId() { return parentId; }
		public String source() { return source; }
		public String english() { return english; }
		public String chinese() { return chinese; }
		public Optional<String> toolEnglish() { return toolEnglish; }
		public Optional<String> toolChinese() { return toolChinese; }
		public Optional<String> disguiseEnglish() { return disguiseEnglish; }
		public Optional<String> disguiseChinese() { return disguiseChinese; }
		public DangerLevel dangerLevel() { return danger; }
		public @Nullable Kind kind() { return kind; }
		public Optional<Mode> toolMode() { return Optional.ofNullable(mode); }
		public Optional<Effect> toolEffect() { return Optional.ofNullable(effect).filter(value -> value != Effect.NONE); }
		public Optional<Identifier> nativeEntity() { return nativeEntity; }
		public AbnormalityEquipment equipment() { return equipment; }
		public List<String> linkedIds() { return linkedIds; }
		public double preference(WorkType type) { return preferences.baseChance(type); }
		public int counter() { return counter; }
		public Map<LcDamageType, Float> retaliation() { return retaliation; }
		public boolean escapable() { return escapable; }
		public long duration() { return duration; }
		public float healing() { return healing; }

		public String key(String field) {
			return "abnormality.ego_abnormalities." + id + "." + field;
		}

		private boolean validTool() {
			if (kind != Kind.TOOL) {
				return !hasTool;
			}
			return hasTool && !escapable && !wildEligible && mode != null && effect != null && effect.supports(mode)
					&& (mode == Mode.INSTANT ? duration == 0 : duration > 0)
					&& Float.isFinite(healing) && healing >= 0;
		}

		public AbnormalityDefinition definition() {
			Supplier<? extends EntityType<?>> type = nativeEntity
					.<Supplier<? extends EntityType<?>>>map(entity -> () -> BuiltInRegistries.ENTITY_TYPE.getOptional(entity).orElseThrow())
					.orElse(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY);
			var traits = traitIds.stream().map(trait -> {
				if (!trait.equals("heal_worker")) {
					throw new IllegalArgumentException("Unknown abnormality trait " + trait);
				}
				return healingTrait(1);
			}).toList();
			var tool = hasTool ? Optional.of(new ToolBehavior(Objects.requireNonNull(mode), duration, stateTag, healingTrait(healing),
					Objects.requireNonNull(effect)))
					: Optional.<ToolBehavior>empty();
			return new AbnormalityDefinition(Optional.of(type), danger, preferences, boxes, counter, retaliation,
					researchStages, wildEligible, blueprints, appearance, scale, escapable, traits, tool, equipment);
		}

		private List<ResearchStage> readResearch(JsonObject entry) {
			if (!entry.has("research_stages")) {
				return List.of(new ResearchStage(CatalogTypes.id(id + "/identity"), revealPoints, Set.of(),
						Map.of(ArchiveSection.NAME, List.of(key("name")))));
			}
			var stages = new ArrayList<ResearchStage>();
			for (var element : entry.getAsJsonArray("research_stages")) {
				var stage = element.getAsJsonObject();
				var sections = new EnumMap<ArchiveSection, List<String>>(ArchiveSection.class);
				var contents = object(stage, "sections");
				for (var section : ArchiveSection.values()) {
					if (contents.has(section.name())) {
						sections.put(section, strings(contents, section.name()));
					}
				}
				stages.add(new ResearchStage(Identifier.parse(stage.get("id").getAsString()),
						longInteger(stage, "points", -1), Set.copyOf(ids(stage, "blueprints")), sections));
			}
			return List.copyOf(stages);
		}

		private Map<Identifier, Blueprint> readBlueprints(JsonObject entry, Set<Identifier> items) {
			var result = new LinkedHashMap<Identifier, Blueprint>();
			if (!entry.has("blueprints")) {
				return Map.of();
			}
			for (var element : entry.getAsJsonArray("blueprints")) {
				var recipe = element.getAsJsonObject();
				var blueprintId = Identifier.parse(recipe.get("id").getAsString());
				var output = Identifier.parse(recipe.get("output").getAsString());
				var ingredients = new ArrayList<Ingredient>();
				items.add(output);
				for (var materialElement : recipe.getAsJsonArray("ingredients")) {
					var material = materialElement.getAsJsonObject();
					var ingredient = Identifier.parse(material.get("item").getAsString());
					items.add(ingredient);
					ingredients.add(new Ingredient(() -> blueprintItem(ingredient), integer(material, "count", 0)));
				}
				if (result.putIfAbsent(blueprintId, new Blueprint(longInteger(recipe, "energy", 0), ingredients,
						() -> blueprintItem(output))) != null) {
					throw new IllegalArgumentException("Duplicate blueprint for " + id + ": " + blueprintId);
				}
			}
			return Map.copyOf(result);
		}

		private void validateResearch(boolean checkRegistries, Set<String> invalid) {
			var stages = new LinkedHashSet<Identifier>();
			researchStages.forEach(stage -> {
				if (!stages.add(stage.id()) || !blueprints.keySet().containsAll(stage.blueprints())) {
					invalid.add(id + "/research_stages/" + stage.id());
				}
			});
			if (researchStages.isEmpty() || !researchStages.getFirst().id().equals(CatalogTypes.id(id + "/identity"))) {
				invalid.add(id + "/identity");
			}
			if (checkRegistries) {
				blueprintItems.stream().filter(item -> BuiltInRegistries.ITEM.getOptional(item).filter(value -> value != Items.AIR).isEmpty())
						.forEach(item -> invalid.add(id + "/blueprints/" + item));
			}
		}
	}

	private static Item blueprintItem(Identifier id) {
		return BuiltInRegistries.ITEM.getOptional(id).filter(item -> item != Items.AIR).orElseThrow();
	}

	private static AbnormalityTrait healingTrait(float amount) {
		return new AbnormalityTrait() {
			@Override
			public void onWorkComplete(Context context) {
				heal(context);
			}

			@Override
			public void onInteract(Context context) {
				heal(context);
			}

			private void heal(Context context) {
				if (amount > 0 && context.worker() != null && context.worker().isAlive()) {
					context.worker().heal(amount);
				}
			}
		};
	}

	public static final class Validation {
		private final Set<String> missing;
		private final Set<String> extra;
		private final Set<String> duplicates;
		private final Set<String> danglingLinks;
		private final Set<String> unresolvedEquipment;
		private final Set<String> invalidTools;
		private final Set<String> missingNames;
		private final Set<String> invalidDefinitions;
		private final Map<EntityType<?>, ResourceKey<AbnormalityDefinition>> nativeIndex;

		private Validation(Set<String> missing, Set<String> extra, Set<String> duplicates, Set<String> danglingLinks,
		                   Set<String> unresolvedEquipment, Set<String> invalidTools, Set<String> missingNames,
		                   Set<String> invalidDefinitions, Map<EntityType<?>, ResourceKey<AbnormalityDefinition>> nativeIndex) {
			this.missing = Set.copyOf(missing);
			this.extra = Set.copyOf(extra);
			this.duplicates = Set.copyOf(duplicates);
			this.danglingLinks = Set.copyOf(danglingLinks);
			this.unresolvedEquipment = Set.copyOf(unresolvedEquipment);
			this.invalidTools = Set.copyOf(invalidTools);
			this.missingNames = Set.copyOf(missingNames);
			this.invalidDefinitions = Set.copyOf(invalidDefinitions);
			this.nativeIndex = Map.copyOf(nativeIndex);
		}

		public Set<String> missing() { return missing; }
		public Set<String> extra() { return extra; }
		public Set<String> duplicates() { return duplicates; }
		public Set<String> danglingLinks() { return danglingLinks; }
		public Set<String> unresolvedEquipment() { return unresolvedEquipment; }
		public Set<String> invalidTools() { return invalidTools; }
		public Set<String> missingNames() { return missingNames; }
		public Set<String> invalidDefinitions() { return invalidDefinitions; }
		public Map<EntityType<?>, ResourceKey<AbnormalityDefinition>> nativeIndex() { return nativeIndex; }

		public boolean valid() {
			return List.of(missing, extra, duplicates, danglingLinks, unresolvedEquipment, invalidTools, missingNames,
					invalidDefinitions).stream().allMatch(Set::isEmpty);
		}

		@Override
		public String toString() {
			return "missing=" + missing + ", extra=" + extra + ", duplicates=" + duplicates + ", links=" + danglingLinks
					+ ", equipment=" + unresolvedEquipment + ", tools=" + invalidTools + ", names=" + missingNames
					+ ", definitions=" + invalidDefinitions;
		}
	}
}
