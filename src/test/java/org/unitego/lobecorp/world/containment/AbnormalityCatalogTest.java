package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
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
	void builtInContentsMatchIndependentRosterAndNativeRegistry() throws IOException {
		var stream = Objects.requireNonNull(getClass().getResourceAsStream("/containment/expected-abnormalities.json"));
		try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			var expected = JsonParser.parseReader(reader).getAsJsonObject();
			var catalog = AbnormalityCatalog.builtIn();
			assertRoster(catalog, expected);
			assertEquals(expected.keySet(), LcAbnormalities.definitionKeys().stream()
					.map(key -> key.identifier().getPath()).collect(Collectors.toSet()));
			for (var entry : catalog.entries()) {
				if (!Set.of("training_rabbits", "the_queen_of_hatred").contains(entry.id())) {
					continue;
				}
				assertEquals(1, entry.equipment().weapons().size());
				assertEquals(3, entry.equipment().armorPieces().size());
				assertEquals(0, entry.equipment().armorSuits().size());
				assertEquals(1, entry.equipment().curios().size());
			}
		}
		assertEquals("training_rabbits", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.TRAINING_RABBITS.get())
				.orElseThrow().identifier().getPath());
		assertEquals("the_queen_of_hatred", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get())
				.orElseThrow().identifier().getPath());
		assertTrue(LcAbnormalities.findByEntityType(EntityType.PIG).isEmpty());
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
				   "equipment":{"weapons":["lobecorp:missing_weapon"],"armor_pieces":["lobecorp:missing_piece"],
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
		assertEquals(Set.of("invalid_tool/weapons/lobecorp:missing_weapon", "invalid_tool/armor_pieces/lobecorp:missing_piece",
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
				   "tool":{"mode":"INSTANT"},"equipment":{"armor_pieces":["lobecorp:standard_training_ego_boots"],
				   "armor_suits":[],"curios":["lobecorp:standard_training_ego_curios"]}}
				]}
				""");
		assertRoster(catalog, JsonParser.parseString("""
				{"empty":{},"tool":{"armor_pieces":["lobecorp:standard_training_ego_boots"],
				 "armor_suits":[],"curios":["lobecorp:standard_training_ego_curios"]}}
				""").getAsJsonObject());
	}

	@Test
	void rejectsRegisteredItemsInTheWrongCategoryAndForeignNativeEntities() {
		var catalog = read("""
				{"entries":[
				  {"id":"wrong_types","source":"fixture","danger_level":"ZAYIN",
				   "native_entity":"minecraft:pig","names":{"en_us":"Sample","zh_cn":"示例"},
				   "equipment":{"weapons":["lobecorp:standard_training_ego_curios","minecraft:stone"],
				    "armor_suits":["lobecorp:standard_training_ego_boots"]}}
				]}
				""");
		var validation = catalog.validate(Set.of("wrong_types"));
		assertEquals(Set.of("wrong_types"), validation.invalidDefinitions());
		assertEquals(Set.of("wrong_types/weapons/lobecorp:standard_training_ego_curios", "wrong_types/weapons/minecraft:stone",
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
				 "names":{"en_us":"Sample","zh_cn":"示例"},"equipment":{"weapons":["lobecorp:screaming_wedge_weapon"]}}]}
				""");
		assertRoster(catalog, JsonParser.parseString("""
				{"crossbow_sample":{"weapons":["lobecorp:screaming_wedge_weapon"]}}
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
			assertEquipment(target, "armor_pieces", entry.equipment().armorPieces());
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
