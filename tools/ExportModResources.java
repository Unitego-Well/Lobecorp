import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

public final class ExportModResources {
	private static final Path GENERATED = Path.of("src/generated/resources");
	private static final Path ASSETS = Path.of("assets/lobecorp");
	private static final Path SLOT = Path.of("data/lobecorp/curios/slots");
	private static final Path TAG = Path.of("data/curios/tags/item");
	private static final String SUIT = "ego_curios_suit.json";

	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected an empty output directory");
		Path output = Path.of(args[0]);
		Files.createDirectory(output);
		var equipment = output.resolve("EGO-Equipment");
		var gifts = output.resolve("EGO-Curios");
		var abnormalities = output.resolve("EGO-Abnormalities");
		var catalog = Path.of("data/lobecorp/catalog/abnormalities.json");
		copy(GENERATED.resolve(catalog), abnormalities.resolve("data/ego_abnormalities/catalog/abnormalities.json"));
		var profiles = new LinkedHashSet<String>();
		for (var entry : read(catalog).getAsJsonArray("entries")) profiles.add(entry.getAsJsonObject().get("id").getAsString());

		try (var slots = Files.list(GENERATED.resolve(SLOT))) {
			for (var slot : slots.filter(path -> path.toString().endsWith(".json")).toList()) {
				var name = slot.getFileName();
				boolean suit = name.toString().equals(SUIT);
				var owner = suit ? equipment : gifts;
				copy(GENERATED.resolve(TAG).resolve(name), owner.resolve(TAG).resolve(name));
				if (suit) {
					var definition = read(SLOT.resolve(name));
					definition.getAsJsonArray("entities").asList().removeIf(id -> id.getAsString().equals("lobecorp:facility_employee"));
					write(owner.resolve(SLOT).resolve(name), definition);
				} else {
					copy(slot, owner.resolve(SLOT).resolve(name));
				}
			}
		}

		var gearIds = new LinkedHashSet<String>();
		var giftIds = new LinkedHashSet<String>();
		var missing = new LinkedHashSet<String>();
		try (var items = Files.list(GENERATED.resolve(ASSETS).resolve("items"))) {
			for (var item : items.sorted().toList()) {
				var name = item.getFileName().toString();
				if (!name.matches("[a-z0-9_]+_(weapon|curios|suit)\\.json") || name.equals("suspended_bell_weapon.json")) continue;
				var id = name.substring(0, name.length() - 5);
				boolean gift = id.endsWith("_curios");
				var owner = gift ? gifts : equipment;
				(gift ? giftIds : gearIds).add(id);
				var itemPath = ASSETS.resolve("items").resolve(name);
				var definition = read(itemPath);
				var model = definition.getAsJsonObject("model");
				if (model.get("type").getAsString().equals("minecraft:select")) {
					var gui = model.getAsJsonArray("cases").asList().stream().map(value -> value.getAsJsonObject())
							.filter(value -> value.get("when").getAsString().equals("gui")).findFirst().orElseThrow();
					model = gui.getAsJsonObject("model");
					if (model.get("type").getAsString().equals("minecraft:condition")) {
						model = model.getAsJsonObject("on_false");
					}
					definition.add("model", model);
					write(owner.resolve(itemPath), definition);
				} else {
					copy(item, owner.resolve(itemPath));
				}
				if (!model.get("type").getAsString().equals("minecraft:model")) {
					throw new IllegalArgumentException("Unsupported item model: " + itemPath);
				}
				var modelPath = asset("models", model.get("model").getAsString(), ".json");
				copy(GENERATED.resolve(modelPath), owner.resolve(modelPath));
				var layer = read(modelPath).getAsJsonObject("textures").get("layer0").getAsString();
				if (layer.startsWith("minecraft:")) continue;
				var texture = asset("textures", layer, ".png");
				var source = Path.of("src/main/resources").resolve(texture);
				if (Files.isRegularFile(source)) copy(source, owner.resolve(texture));
				else missing.add(id);
			}
		}
		for (var locale : List.of("zh_cn", "en_us")) {
			var path = ASSETS.resolve("lang").resolve(locale + ".json");
			var entries = read(path);
			language(gifts, locale, entries, key -> itemName(key, giftIds) || key.contains(".ego_curios_") && !key.endsWith("_suit"));
			language(equipment, locale, entries, key -> itemName(key, gearIds) || key.startsWith("armor_suit.lobecorp.") || key.endsWith(".ego_curios_suit"));
			language(abnormalities, locale, entries, key -> key.startsWith("entity.lobecorp.") && profiles.contains(key.substring("entity.lobecorp.".length())));
			language(output.resolve("SeedOfLight"), locale, entries, key -> key.startsWith("attribute.name.lobecorp."));
		}
		System.out.printf("Profiles: %d; equipment: %d; gifts: %d; missing source icons: %d%n",
				profiles.size(), gearIds.size(), giftIds.size(), missing.size());
	}

	private static Path asset(String folder, String id, String extension) {
		if (!id.matches("lobecorp:[a-z0-9_/]+")) throw new IllegalArgumentException(id);
		return ASSETS.resolve(folder).resolve(id.substring("lobecorp:".length()) + extension);
	}

	private static boolean itemName(String key, Set<String> items) {
		return key.startsWith("item.lobecorp.") && items.contains(key.split("\\.", 4)[2]);
	}

	private static void language(Path owner, String locale, JsonObject entries, Predicate<String> accept) throws IOException {
		var result = new JsonObject();
		entries.entrySet().stream().filter(entry -> accept.test(entry.getKey())).forEach(entry -> result.add(entry.getKey(), entry.getValue()));
		String namespace = owner.getFileName().toString().equals("SeedOfLight") ? "seed_of_light"
				: owner.getFileName().toString().toLowerCase(Locale.ROOT).replace('-', '_');
		write(owner.resolve("assets").resolve(namespace).resolve("lang").resolve(locale + ".json"), result);
	}

	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(GENERATED.resolve(file))).getAsJsonObject();
	}

	private static void write(Path path, JsonObject value) throws IOException {
		Files.createDirectories(path.getParent());
		Files.writeString(path, new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create().toJson(value) + "\n");
	}

	private static void copy(Path source, Path target) throws IOException {
		Files.createDirectories(target.getParent());
		Files.copy(source, target);
	}
}
