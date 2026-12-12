package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ArchiveSection;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog.Kind;

import java.util.List;

public final class CatalogResearch {
	public static final long TOOL_OBSERVATION_LIMIT = 2;
	private static final int LEGACY_ARMOR_PIECE_COUNT = 3;

	private CatalogResearch() {}

	public static String archiveKey(String species, String stage, String entry) {
		return "abnormality.lobecorp." + species + ".research." + stage + "." + entry;
	}

	public static void write(JsonObject entry, String species, Kind kind, DangerLevel danger, int boxes, long identityPoints,
	                         List<Identifier> armor, List<Identifier> weapons) {
		var stages = new JsonArray();
		boolean safeArchive = species.equals("dont_touch_me");
		stages.add(stage(species, "identity", safeArchive || kind == Kind.TOOL ? 0 : identityPoints,
				ArchiveSection.NAME, List.of("abnormality.lobecorp." + species + ".name"), List.of()));
		if (kind == Kind.TOOL) {
			stages.add(archive(species, "usage", 1, ArchiveSection.MANAGEMENT, List.of("title", "details"), List.of()));
			stages.add(archive(species, "risk", 1, ArchiveSection.MANAGEMENT, List.of("title", "details"), List.of()));
		} else {
			stages.add(archive(species, "preferences", safeArchive ? 0 : (boxes + 1L) / 2,
					ArchiveSection.PREFERENCES, List.of("title", "details"), List.of()));
			stages.add(archive(species, "management", safeArchive ? 0 : boxes,
					ArchiveSection.MANAGEMENT, List.of("title", "details"), armor));
			stages.add(archive(species, "escape_weapons", safeArchive ? 0 : 2L * boxes,
					ArchiveSection.BREACH, List.of("title", "details", "relations"), weapons));
		}

		var blueprints = new JsonArray();
		var material = switch (danger) {
			case ZAYIN, TETH -> "minecraft:iron_ingot";
			case HE -> "minecraft:copper_ingot";
			case WAW -> "minecraft:gold_ingot";
			case ALEPH -> "minecraft:diamond";
		};
		int count = switch (danger) {
			case ZAYIN, ALEPH -> 1;
			case TETH -> 2;
			case HE -> 4;
			case WAW -> 3;
		};
		int armorCost = switch (danger) {
			case ZAYIN -> 4;
			case TETH -> 8;
			case HE -> 16;
			case WAW -> 27;
			case ALEPH -> 40;
		};
		int weaponCost = danger == DangerLevel.WAW ? 80 : armorCost * 3;
		armor.forEach(item -> blueprints.add(blueprint(item, armorCost * LEGACY_ARMOR_PIECE_COUNT,
				material, count * LEGACY_ARMOR_PIECE_COUNT)));
		weapons.forEach(item -> blueprints.add(blueprint(item, weaponCost, material, count * 2)));
		entry.add("research_stages", stages);
		entry.add("blueprints", blueprints);
	}

	private static JsonObject archive(String species, String id, long points, ArchiveSection section, List<String> entries,
	                                  List<Identifier> blueprints) {
		return stage(species, id, points, section, entries.stream().map(key -> archiveKey(species, id, key)).toList(), blueprints);
	}

	private static JsonObject stage(String species, String id, long points, ArchiveSection section, List<String> entries,
	                                List<Identifier> blueprints) {
		var stage = new JsonObject();
		stage.addProperty("id", Lobecorp.id(species + "/" + id).toString());
		stage.addProperty("points", points);
		var entriesJson = new JsonArray();
		entries.forEach(entriesJson::add);
		var sections = new JsonObject();
		sections.add(section.name(), entriesJson);
		stage.add("sections", sections);
		var blueprintIds = new JsonArray();
		blueprints.forEach(item -> blueprintIds.add(item.toString()));
		stage.add("blueprints", blueprintIds);
		return stage;
	}

	private static JsonObject blueprint(Identifier item, int cost, String material, int count) {
		var blueprint = new JsonObject();
		blueprint.addProperty("id", item.toString());
		blueprint.addProperty("output", item.toString());
		blueprint.addProperty("energy", cost);
		var ingredient = new JsonObject();
		ingredient.addProperty("item", material);
		ingredient.addProperty("count", count);
		var ingredients = new JsonArray();
		ingredients.add(ingredient);
		blueprint.add("ingredients", ingredients);
		return blueprint;
	}
}
