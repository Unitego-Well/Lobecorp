package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.generator.SourceTree;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.SpawnEggItems;
import org.unitego.lobecorp.registry.world.item.TestItems;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbnormalityCatalogTest {
	@Test
	void generatedCatalogMatchesJavaDefinitions() throws IOException {
		var path = SourceTree.resolve(Path.of("src/generated/resources/data/ego_abnormalities/catalog/abnormalities.json"));
		assertTrue(Files.isRegularFile(path), "Run DataGen to generate " + path);
		try (var reader = Files.newBufferedReader(path)) {
			var generated = JsonParser.parseReader(reader).getAsJsonObject();
			var defined = JsonParser.parseString(AbnormalityCatalogEntries.createJson().toString()).getAsJsonObject();
			assertEquals(defined, generated);
			for (var element : generated.getAsJsonArray("entries")) {
				var entry = element.getAsJsonObject();
				if ("TOOL".equals(entry.get("kind").getAsString())) {
					assertEquals(0, entry.getAsJsonObject("work").get("reveal_points").getAsLong(), entry.get("id").getAsString());
				}
			}
		}
	}

	@Test
	void builtInContentsMatchDefinitionsAndNativeRegistry() {
		var catalog = AbnormalityCatalog.builtIn();
		var ids = AbnormalityCatalog.defined().entries().stream().map(AbnormalityCatalog.Entry::id).collect(Collectors.toSet());
		assertEquals(85, catalog.entries().size());
		var validation = catalog.validate(ids);
		assertTrue(validation.valid(), validation::toString);
		assertEquals(ids, LcAbnormalities.definitionKeys().stream()
				.map(key -> key.identifier().getPath()).collect(Collectors.toSet()));
		assertEquals(85, validation.nativeIndex().size());
		assertEquals(83, AbnormalitieEntityTypes.CATALOG_STAND_INS.size());
		assertEquals(83, SpawnEggItems.CATALOG_ABNORMALITIES.size());
		for (var entry : catalog.entries()) {
			var definition = entry.definition();
			assertEquals(entry.id(), LcAbnormalities.findByEntityType(definition.entityType().orElseThrow().get())
					.orElseThrow().identifier().getPath());
			definition.appearance().ifPresent(id ->
					assertTrue("minecraft".equals(id.getNamespace()) && BuiltInRegistries.ENTITY_TYPE.getOptional(id)
							.filter(type -> type.getCategory() != MobCategory.MISC).isPresent(), () -> entry.id() + ": " + id));
		}
		assertEquals("training_rabbits", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.TRAINING_RABBITS.get())
				.orElseThrow().identifier().getPath());
		assertEquals("the_queen_of_hatred", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get())
				.orElseThrow().identifier().getPath());
		assertTrue(LcAbnormalities.findByEntityType(EntityType.PIG).isEmpty());
	}

	@Test
	void nativeDefinitionsKeepTheirExactEquipment() {
		var entries = AbnormalityCatalog.builtIn().entries().stream()
				.collect(Collectors.toMap(AbnormalityCatalog.Entry::id, AbnormalityCatalog.Entry::equipment));
		var rabbits = entries.get("training_rabbits");
		assertEquals(List.of(EgoWeaponItems.STANDARD_TRAINING_EGO.getId()), rabbits.weapons());
		assertEquals(List.of(EgoArmorItems.STANDARD_TRAINING_EGO_SUIT.item().getId()), rabbits.armorSuits());
		assertEquals(List.of(EgoCuriosItems.STANDARD_TRAINING_EGO.getId()), rabbits.curios());

		var queen = entries.get("the_queen_of_hatred");
		assertEquals(List.of(EgoWeaponItems.IN_THE_NAME_OF_LOVE_AND_HATE.getId()), queen.weapons());
		assertEquals(List.of(EgoArmorItems.IN_THE_NAME_OF_LOVE_AND_HATE_SUIT.item().getId()), queen.armorSuits());
		assertEquals(List.of(EgoCuriosItems.IN_THE_NAME_OF_LOVE_AND_HATE.getId()), queen.curios());
	}

	@Test
	void builtInEquipmentCoversRegisteredAbnormalityEquipmentExactlyOnce() {
		var weapons = new HashSet<Identifier>();
		var armor = new HashSet<Identifier>();
		var curios = new HashSet<Identifier>();
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var equipment = entry.equipment();
			addUnique(weapons, equipment.weapons());
			addUnique(armor, equipment.armorSuits());
			addUnique(curios, equipment.curios());
		}
		assertEquals(66, weapons.size());
		assertEquals(63, armor.size());
		assertEquals(70, curios.size());
		assertEquals(registeredWeaponsExcept( Set.of(
				"detonating_baton_weapon", "comprehension_teth_weapon", "comprehension_he_weapon")), weapons);
		assertEquals(EgoArmorItems.SUITS.keySet(), armor);
		for (var id : armor) {
			assertTrue(id.getPath().endsWith("_suit"));
			for (var suffix : List.of("chestplate", "leggings", "boots")) {
				var removed = id.withPath(path -> path.substring(0, path.length() - 4) + suffix);
				assertTrue(BuiltInRegistries.ITEM.getOptional(removed).isEmpty(), removed.toString());
			}
		}
		assertEquals(registeredExcept(EgoCuriosItems.REGISTER, Set.of("comprehension_eye_curios", "comprehension_back_curios")), curios);
		assertFalse(weapons.contains(TestItems.SUSPENDED_BELL.getId()));
	}

	private static Set<Identifier> registeredWeaponsExcept(Set<String> excluded) {
		return EgoWeaponItems.BUILDERS.keySet().stream().map(DeferredHolder::getId)
				.filter(id -> !excluded.contains(id.getPath())).collect(Collectors.toSet());
	}

	private static Set<Identifier> registeredExcept(DeferredRegister.Items items, Set<String> excluded) {
		return items.getEntries().stream().map(DeferredHolder::getId)
				.filter(id -> !excluded.contains(id.getPath())).collect(Collectors.toSet());
	}

	private static void addUnique(Set<Identifier> registered, List<Identifier> equipment) {
		for (var id : equipment) {
			assertTrue(registered.add(id), () -> "Duplicate equipment association: " + id);
		}
	}

	@Test
	void catalogResearchCoversEveryEntryAndOnlyWeaponsAndSuits() {
		var allBlueprints = new HashSet<Identifier>();
		int tools = 0;
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var definition = entry.definition();
			var stages = definition.researchStages();
			var blueprints = definition.blueprints();
			assertEquals(entry.id() + "/identity", stages.getFirst().id().getPath());
			if (entry.toolMode().isPresent()) {
				tools++;
				assertTrue(entry.healing() > 0 || entry.toolEffect().isPresent(), entry.id());
				assertEquals(List.of(0L, 1L, 1L), stages.stream().map(AbnormalityDefinition.ResearchStage::requiredPoints).toList());
				assertTrue(blueprints.isEmpty());
			} else {
				assertEquals(4, stages.size());
				if (entry.id().equals("dont_touch_me")) {
					assertTrue(stages.stream().allMatch(stage -> stage.requiredPoints() == 0));
				} else {
					assertEquals((definition.boxCount() + 1L) / 2, stages.get(1).requiredPoints());
					assertEquals(definition.boxCount(), stages.get(2).requiredPoints());
					assertEquals(definition.boxCount() * 2L, stages.get(3).requiredPoints());
				}
				assertEquals(Set.copyOf(entry.equipment().armorSuits()), stages.get(2).blueprints());
				assertEquals(Set.copyOf(entry.equipment().weapons()), stages.get(3).blueprints());
			}
			assertEquals(blueprints.keySet(), stages.stream().flatMap(stage -> stage.blueprints().stream()).collect(Collectors.toSet()));
			blueprints.forEach((id, blueprint) -> {
				assertTrue(allBlueprints.add(id));
				assertEquals(id, BuiltInRegistries.ITEM.getKey(blueprint.output()));
				assertFalse(entry.equipment().curios().contains(id));
				boolean weapon = entry.equipment().weapons().contains(id);
				assertEquals(!weapon, entry.equipment().armorSuits().contains(id));
				var ingredient = blueprint.ingredients().getFirst();
				switch (definition.dangerLevel()) {
					case ZAYIN -> assertPrice(blueprint, ingredient, 12, Items.IRON_INGOT, weapon ? 2 : 3);
					case TETH -> assertPrice(blueprint, ingredient, 24, Items.IRON_INGOT, weapon ? 4 : 6);
					case HE -> assertPrice(blueprint, ingredient, 48, Items.COPPER_INGOT, weapon ? 8 : 12);
					case WAW -> assertPrice(blueprint, ingredient, weapon ? 80 : 81, Items.GOLD_INGOT, weapon ? 6 : 9);
					case ALEPH -> assertPrice(blueprint, ingredient, 120, Items.DIAMOND, weapon ? 2 : 3);
				}
			});
		}
		assertEquals(17, tools);
		assertEquals(129, allBlueprints.size());
	}

	@Test
	void onlyCurrentSuitBlueprintAuthorizesManufacture() {
		var definition = AbnormalityCatalog.builtIn().entries().stream()
				.filter(entry -> entry.id().equals("training_rabbits")).findFirst().orElseThrow().definition();
		var management = definition.researchStages().get(2);
		var suitId = EgoArmorItems.STANDARD_TRAINING_EGO_SUIT.item().getId();
		var removed = Identifier.parse("lobecorp:standard_training_ego_boots");
		var oldStage = new AbnormalityDefinition.ResearchStage(management.id(), 0, Set.of(removed));
		var legacy = FacilityResearch.EMPTY.unlock(oldStage);
		assertFalse(legacy.canManufacture(definition, suitId));
		assertFalse(legacy.canManufacture(definition, removed));
		var current = FacilityResearch.EMPTY.award(management.requiredPoints()).unlock(management);
		assertTrue(current.canManufacture(definition, suitId));
		assertFalse(current.canManufacture(definition, removed));
	}

	private static void assertPrice(AbnormalityDefinition.Blueprint blueprint, AbnormalityDefinition.Ingredient ingredient,
	                                int energy, Item material, int count) {
		assertEquals(energy, blueprint.energyCost());
		assertEquals(1, blueprint.ingredients().size());
		assertSame(material, ingredient.item());
		assertEquals(count, ingredient.count());
	}

	@Test
	void generatedLanguagesContainTheExactCatalogNames() throws IOException {
		for (var language : List.of("en_us", "zh_cn")) {
			var stream = Objects.requireNonNull(getClass().getResourceAsStream("/assets/lobecorp/lang/" + language + ".json"));
			try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				var generated = JsonParser.parseReader(reader).getAsJsonObject();
				for (var entry : AbnormalityCatalog.builtIn().entries()) {
					assertEquals(language.equals("en_us") ? entry.english() : entry.chinese(),
							generated.get(entry.key("name")).getAsString());
					for (var stage : entry.definition().researchStages()) {
						stage.archiveEntries().values().stream().flatMap(List::stream)
								.forEach(key -> assertTrue(generated.has(key) && !generated.get(key).getAsString().isBlank(), key));
					}
				}
			}
		}
	}

	@Test
	void syntheticEntriesBuildAllToolModesAndShareTheStandInEntity() {
		var catalog = read("""
				{"entries":[
				  {"id":"test_parent","code":"TEST-01","source":"fixture","danger_level":"ZAYIN",
				   "names":{"en_us":"Sample parent","zh_cn":"示例父项"},
				   "stand_in":{"entity_type":"minecraft:goat","scale":1.25},"traits":["heal_worker"]},
				  {"id":"test_child","parent_id":"test_parent","source":"fixture","danger_level":"HE","kind":"SPECIAL",
				   "names":{"en_us":"Sample child","zh_cn":"示例子项"},"linked_ids":["test_instant"]},
				  {"id":"test_instant","source":"fixture","danger_level":"TETH","kind":"TOOL",
				   "names":{"en_us":"Instant sample","zh_cn":"瞬发样本"},"tool":{"mode":"INSTANT","heal":2}},
				  {"id":"test_channelled","source":"fixture","danger_level":"TETH","kind":"TOOL",
				   "names":{"en_us":"Channelled sample","zh_cn":"驻留样本"},"tool":{"mode":"CHANNELLED","duration_ticks":60}},
				  {"id":"test_borrowed","source":"fixture","danger_level":"TETH","kind":"TOOL",
				   "names":{"en_us":"Borrowed sample","zh_cn":"借用样本"},
				   "tool":{"mode":"BORROWED","duration_ticks":80,"state_tag":"lobecorp:state.test_tool"}}
				]}
				""");
		var expected = JsonParser.parseString("""
				{"test_parent":{},"test_child":{},"test_instant":{},"test_channelled":{},"test_borrowed":{}}
				""").getAsJsonObject();
		assertRoster(catalog, expected);
		var definitions = new HashMap<String, AbnormalityDefinition>();
		for (var entry : catalog.entries()) {
			var definition = entry.definition();
			assertSame(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get(), definition.entityType().orElseThrow().get());
			definitions.put(entry.id(), definition);
		}
		var child = catalog.entries().stream().filter(entry -> entry.id().equals("test_child")).findFirst().orElseThrow();
		assertTrue(child.code().isEmpty());
		assertEquals("test_parent", child.parentId().orElseThrow());
		assertEquals(List.of("test_instant"), child.linkedIds());
		assertEquals(1.25F, definitions.get("test_parent").appearanceScale());
		assertEquals(1, definitions.get("test_parent").traits().size());
		assertEquals(ToolBehavior.Mode.INSTANT, definitions.get("test_instant").toolBehavior().orElseThrow().mode());
		assertEquals(ToolBehavior.Mode.CHANNELLED, definitions.get("test_channelled").toolBehavior().orElseThrow().mode());
		assertEquals(ToolBehavior.Mode.BORROWED, definitions.get("test_borrowed").toolBehavior().orElseThrow().mode());
		assertTrue(LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get()).isEmpty());
	}

	@Test
	void reportsCatalogErrorsByCategory() {
		var catalog = read("""
				{"entries":[
				  {"id":"duplicate","source":"fixture","danger_level":"ZAYIN","names":{"en_us":"Sample","zh_cn":"示例"}},
				  {"id":"duplicate","source":"fixture","danger_level":"ZAYIN","names":{"en_us":"Sample","zh_cn":"示例"}},
				  {"id":"invalid_tool","source":"fixture","danger_level":"TETH","kind":"TOOL","parent_id":"bad_parent",
				   "names":{"en_us":"Unknown mode"},"linked_ids":["missing_link"],"tool":{"mode":"UNKNOWN"},
				   "equipment":{"weapons":["lobecorp:missing_weapon"],
				    "armor_suits":["lobecorp:missing_suit"],"curios":["lobecorp:missing_curio"]}},
				  {"id":"unreachable_tool","source":"fixture","danger_level":"TETH","kind":"TOOL",
				   "names":{"en_us":"Missing duration","zh_cn":"缺少时长"},"tool":{"mode":"BORROWED"}}
				]}
				""");
		var validation = catalog.validate(Set.of("duplicate", "expected_only"));
		assertFalse(validation.valid());
		assertEquals(Set.of("expected_only"), validation.missing());
		assertEquals(Set.of("invalid_tool", "unreachable_tool"), validation.extra());
		assertEquals(Set.of("duplicate"), validation.duplicates());
		assertEquals(Set.of("invalid_tool/parent_id/bad_parent", "invalid_tool/linked_ids/missing_link"), validation.danglingLinks());
		assertEquals(Set.of("invalid_tool/weapons/lobecorp:missing_weapon",
				"invalid_tool/armor_suits/lobecorp:missing_suit", "invalid_tool/curios/lobecorp:missing_curio"),
				validation.unresolvedEquipment());
		assertEquals(Set.of("invalid_tool", "unreachable_tool"), validation.invalidTools());
		assertEquals(Set.of("invalid_tool/zh_cn"), validation.missingNames());
	}

	@Test
	void expectedRosterAcceptsStandInsToolsAndDifferentEquipmentCounts() {
		var catalog = read("""
				{"entries":[
				  {"id":"empty","source":"fixture","danger_level":"ZAYIN","names":{"en_us":"Empty","zh_cn":"空"}},
				  {"id":"tool","source":"fixture","danger_level":"HE","kind":"TOOL","names":{"en_us":"Tool","zh_cn":"工具"},
				   "tool":{"mode":"INSTANT"},"equipment":{"armor_suits":["ego_equipment:standard_training_ego_suit"],"curios":["ego_curios:standard_training_ego_curios"]}}
				]}
				""");
		assertRoster(catalog, JsonParser.parseString("""
				{"empty":{},"tool":{"armor_suits":["ego_equipment:standard_training_ego_suit"],"curios":["ego_curios:standard_training_ego_curios"]}}
				""").getAsJsonObject());
	}

	@Test
	void rejectsRegisteredItemsInTheWrongCategoryAndForeignNativeEntities() {
		var catalog = read("""
				{"entries":[
				  {"id":"wrong_types","source":"fixture","danger_level":"ZAYIN",
				   "native_entity":"minecraft:pig","names":{"en_us":"Sample","zh_cn":"示例"},
				   "equipment":{"weapons":["ego_curios:standard_training_ego_curios","minecraft:stone"],
				    "armor_suits":["lobecorp:standard_training_ego_boots"]}}
				]}
				""");
		var validation = catalog.validate(Set.of("wrong_types"));
		assertEquals(Set.of("wrong_types"), validation.invalidDefinitions());
		assertEquals(Set.of("wrong_types/weapons/ego_curios:standard_training_ego_curios", "wrong_types/weapons/minecraft:stone",
				"wrong_types/armor_suits/lobecorp:standard_training_ego_boots"), validation.unresolvedEquipment());
		assertTrue(validation.nativeIndex().isEmpty());
	}

	@Test
	void rejectsFractionalAndNonNumericIntegerFields() {
		assertThrows(IllegalArgumentException.class, () -> read("{\"schema_version\":1.9,\"entries\":[]}"));
		assertThrows(IllegalArgumentException.class, () -> read("{\"schema_version\":\"1\",\"entries\":[]}"));
		assertThrows(IllegalArgumentException.class, () -> read("""
				{"entries":[{"id":"fractional","source":"fixture","danger_level":"ZAYIN","kind":"TOOL",
				 "names":{"en_us":"Sample","zh_cn":"示例"},"tool":{"mode":"INSTANT","duration_ticks":0.5}}]}
				"""));
	}

	@Test
	void acceptsRegisteredEgoCrossbowAsAWeapon() {
		var catalog = read("""
				{"entries":[{"id":"crossbow_sample","source":"fixture","danger_level":"ZAYIN",
				 "names":{"en_us":"Sample","zh_cn":"示例"},"equipment":{"weapons":["ego_equipment:screaming_wedge_weapon"]}}]}
				""");
		assertRoster(catalog, JsonParser.parseString("""
				{"crossbow_sample":{"weapons":["ego_equipment:screaming_wedge_weapon"]}}
				""").getAsJsonObject());
	}

	@Test
	void rejectsIntegerOverflowAtTheCatalogReader() {
		assertThrows(IllegalArgumentException.class, () -> read("""
				{"entries":[{"id":"overflow","source":"fixture","danger_level":"ZAYIN",
				 "names":{"en_us":"Sample","zh_cn":"示例"},"work":{"boxes":2147483648}}]}
				"""));
		assertThrows(IllegalArgumentException.class, () -> read("""
				{"entries":[{"id":"overflow","source":"fixture","danger_level":"ZAYIN","kind":"TOOL",
				 "names":{"en_us":"Sample","zh_cn":"示例"},"tool":{"mode":"BORROWED","duration_ticks":9223372036854775808}}]}
				"""));
	}

	private static void assertRoster(AbnormalityCatalog catalog, JsonObject expected) {
		var validation = catalog.validate(expected.keySet());
		assertTrue(validation.valid(), validation::toString);
		for (var entry : catalog.entries()) {
			var target = expected.getAsJsonObject(entry.id());
			assertEquals(Optional.ofNullable(target.get("native_entity")).map(value -> Identifier.parse(value.getAsString())),
					entry.nativeEntity(), entry.id());
			assertEquipment(target, "weapons", entry.equipment().weapons());
			assertEquipment(target, "armor_suits", entry.equipment().armorSuits());
			assertEquipment(target, "curios", entry.equipment().curios());
		}
	}

	private static void assertEquipment(JsonObject target, String key, List<Identifier> registered) {
		var expected = new ArrayList<Identifier>();
		if (target.has(key)) {
			target.getAsJsonArray(key).forEach(id -> expected.add(Identifier.parse(id.getAsString())));
		}
		assertEquals(expected, registered, key);
	}

	private static AbnormalityCatalog read(String contents) {
		return AbnormalityCatalog.read(new StringReader(contents));
	}
}
