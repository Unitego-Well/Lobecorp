package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ArchiveSection;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog.Kind;

import java.util.List;

public final class CatalogResearch {
	public static final long TOOL_OBSERVATION_LIMIT = 2;

	private CatalogResearch() {}

	public static String archiveKey(String species, String stage, String entry) {
		return "abnormality.ego_abnormalities." + species + ".research." + stage + "." + entry;
	}

	public static void write(JsonObject entry, String species, Kind kind, DangerLevel danger, int boxes, long identityPoints,
	                         List<Identifier> armor, List<Identifier> weapons) {
		var stages = new JsonArray();
		boolean safeArchive = species.equals("dont_touch_me");
		stages.add(stage(species, "identity", safeArchive || kind == Kind.TOOL ? 0 : identityPoints,
				ArchiveSection.NAME, List.of("abnormality.ego_abnormalities." + species + ".name"), List.of()));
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
		var price = switch (danger) {
			case ZAYIN -> new Price("minecraft:iron_ingot", 12, 3, 12, 2);
			case TETH -> new Price("minecraft:iron_ingot", 24, 6, 24, 4);
			case HE -> new Price("minecraft:copper_ingot", 48, 12, 48, 8);
			case WAW -> new Price("minecraft:gold_ingot", 81, 9, 80, 6);
			case ALEPH -> new Price("minecraft:diamond", 120, 3, 120, 2);
		};
		armor.forEach(item -> blueprints.add(blueprint(item, price.suitEnergy(), price.material(), price.suitCount())));
		weapons.forEach(item -> blueprints.add(blueprint(item, price.weaponEnergy(), price.material(), price.weaponCount())));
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
		stage.addProperty("id", CatalogTypes.id(species + "/" + id).toString());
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

	private record Price(String material, int suitEnergy, int suitCount, int weaponEnergy, int weaponCount) {}
}
