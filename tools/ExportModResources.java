import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

public final class ExportModResources {
	private static final Path GENERATED = Path.of("src/generated/resources");
	private static final Path SEED = Path.of("assets/seed_of_light");
	private static final Path EQUIPMENT = Path.of("assets/ego_equipment");
	private static final Path CONTAINMENT = Path.of("assets/containment");
	private static final Path ASSETS = Path.of("assets/lobecorp");
	private static final Path GIFTS = Path.of("assets/ego_curios");
	private static final Path SLOT = Path.of("data/ego_curios/curios/slots");
	private static final Path TAG = Path.of("data/curios/tags/item");
	private static final List<String> STATIONS = List.of("containment_core", "work_terminal", "facility_console",
			"ego_research_bench", "airtight_door", "heavy_blast_door", "qliphoth_energy_gate", "qliphoth_suppressor",
			"blast_observation_window", "containment_gate_part", "custom_door_node", "containment_alarm_lamp", "special_archive_terminal");
	private static final List<String> TOOLS = List.of("facility_linker", "dormant_egg", "echo_shard", "anomaly_trace_carrier",
			"repression_suppressor", "relocation_sealer", "borrowed_abnormality_tool", "containment_encapsulator",
			"awakening_catalyst_zayin", "awakening_catalyst_teth", "awakening_catalyst_he", "awakening_catalyst_waw", "awakening_catalyst_aleph");

	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected an empty output directory");
		Path output = Path.of(args[0]);
		Files.createDirectory(output);
		var equipment = output.resolve("EGO-Equipment");
		var gifts = output.resolve("EGO-Curios");
		var abnormalities = output.resolve("EGO-Abnormalities");
		var seed = output.resolve("SeedOfLight");
		var containment = output.resolve("Containment");

		exportVisuals(seed, equipment, gifts, abnormalities);
		exportFacilityResources(containment, equipment);
		var catalog = Path.of("data/ego_abnormalities/catalog/abnormalities.json");
		copy(GENERATED.resolve(catalog), abnormalities.resolve("data/ego_abnormalities/catalog/abnormalities.json"));
		var profiles = new LinkedHashSet<String>();
		for (var entry : read(catalog).getAsJsonArray("entries")) profiles.add(entry.getAsJsonObject().get("id").getAsString());

		encounterResources(containment);
		for (var profile : profiles) {
			spawnEgg(abnormalities, Path.of("assets/ego_abnormalities"), profile);
		}
		queenParticles(abnormalities);
		particles(equipment, List.of("solemn_lament_butterfly_black", "solemn_lament_butterfly_white"));
		combatResources(equipment, seed);

		exportGiftSlots(gifts);
		var gearIds = new LinkedHashSet<String>();
		var giftIds = new LinkedHashSet<String>();
		var missing = new LinkedHashSet<String>();
		exportItems(EQUIPMENT, equipment, gearIds, missing);
		exportItems(GIFTS, gifts, giftIds, missing);
		for (var locale : List.of("zh_cn", "en_us")) {
			var path = ASSETS.resolve("lang").resolve(locale + ".json");
			var entries = read(path);
			stationLanguage(containment, locale, entries);
			language(gifts, locale, entries, key -> itemName(key, giftIds) || key.contains(".ego_curios_") && !key.endsWith("_suit"));
			language(equipment, locale, entries, key -> itemName(key, gearIds) || key.startsWith("armor_suit.ego_equipment.")
					|| key.equals("tag.item.ego_equipment.weapon_type.crossbow")
					|| key.equals("entity.ego_equipment.love_and_hate_star")
					|| key.startsWith("effect.ego_equipment.ego_"));
			language(abnormalities, locale, entries, key -> key.startsWith("callout.ego_abnormalities.the_queen_of_hatred.")
					|| key.matches("entity\\.ego_abnormalities\\.magic_(normal|homing|burst)_star")
					|| key.equals("tag.entity_type.lobecorp.boss")
					|| key.startsWith("entity_skill.ego_abnormalities.the_queen_of_hatred_")
					|| key.startsWith("entity.ego_abnormalities.") && profiles.contains(key.substring("entity.ego_abnormalities.".length())));
			var hud = "seed_of_light.configuration.client.hud";
			var statusKeys = Set.of(hud, hud + ".statusBars", hud + ".healthStyle", hud + ".rationalityStyle",
					hud + ".shieldStyle", hud + ".style.default", hud + ".style.vanilla", hud + ".style.new");
			language(seed, locale, entries, key -> statusKeys.contains(key) || key.startsWith("tooltip.seed_of_light.equipment_requirements.")
					|| key.startsWith("jade.seed_of_light.") || key.equals("config.jade.plugin_seed_of_light.entity_information")
					|| key.equals("entity.seed_of_light.entity_corpse") || key.equals("entity.seed_of_light.entity_corpse.display_name"));
		}
		System.out.printf("Profiles: %d; equipment: %d; gifts: %d; missing source icons: %d%n",
				profiles.size(), gearIds.size(), giftIds.size(), missing.size());
		missing.forEach(path -> System.out.println("Missing source icon: " + path));
	}

	private static void exportItems(Path assets, Path owner, Set<String> ids, Set<String> missing) throws IOException {
		var pattern = assets.equals(GIFTS) ? "[a-z0-9_]+_curios\\.json" : "[a-z0-9_]+_(weapon|suit)\\.json";
		try (var items = Files.list(GENERATED.resolve(assets).resolve("items"))) {
			for (var item : items.sorted().toList()) {
				var name = item.getFileName().toString();
				if (!name.matches(pattern) || name.equals("suspended_bell_weapon.json")) continue;

				var id = name.substring(0, name.length() - 5);
				ids.add(id);
				exportItem(GENERATED.relativize(item), owner, id, missing);
			}
		}
	}

	private static void exportItem(Path itemPath, Path owner, String id, Set<String> missing) throws IOException {
		var definition = read(itemPath);
		var model = definition.getAsJsonObject("model");
		if (model.get("type").getAsString().equals("minecraft:select")) {
			var special = model.getAsJsonObject("fallback");
			var gui = model.getAsJsonArray("cases").asList().stream().map(value -> value.getAsJsonObject())
					.filter(value -> value.get("when").getAsString().equals("gui")).findFirst().orElseThrow();
			model = gui.getAsJsonObject("model");
			if (model.get("type").getAsString().equals("minecraft:condition")) {
				model = model.getAsJsonObject("on_false");
			}
			if (id.endsWith("_weapon") && special != null && special.has("base") && geometry(owner, "weapon", id)) {
				gui.add("model", model);
				var transform = asset("models", special.get("base").getAsString(), ".json");
				copy(Path.of("src/main/resources").resolve(transform), owner.resolve(transform));
			} else {
				definition.add("model", model);
			}
			write(owner.resolve(itemPath), definition);
		} else {
			copy(GENERATED.resolve(itemPath), owner.resolve(itemPath));
		}
		if (!model.get("type").getAsString().equals("minecraft:model")) {
			throw new IllegalArgumentException("Unsupported item model: " + itemPath);
		}

		var modelPath = asset("models", model.get("model").getAsString(), ".json");
		var icon = read(modelPath);
		var textures = icon.getAsJsonObject("textures");
		var layer = textures.get("layer0").getAsString();
		if (!layer.startsWith("minecraft:")) {
			var texture = asset("textures", layer, ".png");
			var source = Path.of("src/main/resources").resolve(texture);
			if (Files.isRegularFile(source)) {
				if (!Files.exists(owner.resolve(texture))) {
					copy(source, owner.resolve(texture));
				}
			} else {
				missing.add(texture.toString());
			}
		}
		copy(GENERATED.resolve(modelPath), owner.resolve(modelPath));
	}

	private static void exportGiftSlots(Path gifts) throws IOException {
		try (var slots = Files.list(GENERATED.resolve(SLOT))) {
			for (var slot : slots.filter(path -> path.toString().endsWith(".json")).toList()) {
				var name = slot.getFileName();
				if (!name.toString().startsWith("ego_curios_")) continue;
				copy(GENERATED.resolve(TAG).resolve(name), gifts.resolve(TAG).resolve(name));
				copy(slot, gifts.resolve(SLOT).resolve(name));
			}
		}
	}

	private static void exportVisuals(Path seed, Path equipment, Path gifts, Path abnormalities) throws IOException {
		for (var channel : List.of("physics", "spirit", "erosion", "the_soul")) {
			var icon = SEED.resolve("textures/gui/sprites/jade/" + channel + ".png");
			copy(Path.of("src/main/resources").resolve(icon), seed.resolve(icon));
		}
		exportStatusHud(seed);
		var animations = Path.of("src/main/resources/data/lobecorp/geckolib");
		copy(animations.resolve("models/entity/player/player.geo.json"), seed.resolve("data/seed_of_light/rig/player.geo.json"));
		for (var action : List.of("mimicry_weapon", "love_and_hate", "life_for_a_daredevil", "magic_bullet", "solemn_lament")) {
			var file = action + ".animation.json";
			copy(animations.resolve("animations/entity/player").resolve(file), equipment.resolve("data/ego_equipment/animations/player").resolve(file));
		}
		exportShaders(seed);
		exportMark(abnormalities);
		var lines = Path.of("assets/ego_abnormalities/callouts/the_queen_of_hatred.json");
		copy(GENERATED.resolve(lines), abnormalities.resolve(lines));
		var bosses = Path.of("data/lobecorp/tags/entity_type/boss.json");
		copy(GENERATED.resolve(bosses), abnormalities.resolve(bosses));
		var gecko = Path.of("assets/ego_abnormalities/geckolib");
		for (var armor : List.of("in_the_name_of_love_and_hate", "magic_bullet")) {
			if (!geometry(equipment, "armor", armor)) throw new IOException("Missing suit geometry: " + armor);
		}
		for (var gift : List.of("in_the_name_of_love_and_hate_curios", "magic_bullet_curios", "paradise_lost_curios", "comprehension_back_curios")) {
			if (!geometry(gifts, "curio", gift)) throw new IOException("Missing gift geometry: " + gift);
		}
		for (var entity : List.of("training_rabbits", "the_queen_of_hatred", "the_queen_of_hatred_snake")) {
			for (var path : List.of("models/entity/" + entity + ".geo.json", "animations/entity/" + entity + ".animation.json")) {
				copy(Path.of("src/main/resources/data/ego_abnormalities/geckolib").resolve(path), abnormalities.resolve(gecko).resolve(path));
			}
			var texture = gecko.resolve("textures/entity/" + entity + ".png");
			copy(Path.of("src/main/resources").resolve(texture), abnormalities.resolve(texture));
		}
		var hysterical = gecko.resolve("textures/entity/the_queen_of_hatred_hysterical.png");
		copy(Path.of("src/main/resources").resolve(hysterical), abnormalities.resolve(hysterical));
	}

	private static void exportMark(Path abnormalities) throws IOException {
		var mark = Path.of("assets/ego_abnormalities/textures/mob_effect/hatred_mark.png");
		var original = Path.of("../EGO-Abnormalities/src/main/resources").resolve(mark);
		byte[] digest;
		try {
			digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(original));
		} catch (NoSuchAlgorithmException error) {
			throw new IOException(error);
		}
		if (!HexFormat.of().formatHex(digest).equals("8af860db07d81fd39617c6c3fefa70315291adc9a1f05672d6c2fe5c0910e7f3")) {
			throw new IOException("Changed original Queen mark texture: " + original);
		}

		copy(original, abnormalities.resolve(mark));
	}

	private static void exportFacilityResources(Path containment, Path equipment) throws IOException {
		var gecko = CONTAINMENT.resolve("geckolib");
		var animations = Path.of("src/main/resources/data/lobecorp/geckolib");
		for (var path : List.of("models/entity/sweeper_a.geo.json", "animations/entity/sweeper_a.animation.json")) {
			copy(Path.of("src/main/resources/data/containment/geckolib").resolve(path), containment.resolve(gecko).resolve(path));
		}
		for (var path : List.of("sweeper_a.png", "sweeper_a_glowmask.png")) {
			var texture = gecko.resolve("textures/entity").resolve(path);
			copy(Path.of("src/main/resources").resolve(texture), containment.resolve(texture));
		}
		sounds(containment, key -> key.startsWith("entity.violet.")
				|| key.startsWith("entity.sweeper."));
		sounds(equipment, key -> key.startsWith("item.solemn_lament_weapon.attack."));
		for (var entity : List.of("fruit_of_understanding", "grant_us_love", "fruit_bullet")) {
			if (!geometry(containment, "entity", entity)) throw new IOException("Missing violet model: " + entity);
			var glow = gecko.resolve("textures/entity/" + entity + "_glowmask.png");
			copy(Path.of("src/main/resources").resolve(glow), containment.resolve(glow));
			if (entity.equals("fruit_bullet")) continue;
			for (var folder : List.of("items", "models/item")) {
				var file = CONTAINMENT.resolve(folder + "/" + entity + "_spawn_egg.json");
				copy(GENERATED.resolve(file), containment.resolve(file));
			}
			var egg = CONTAINMENT.resolve("textures/item/spawn_egg/" + entity + "_spawn_egg.png");
			copy(Path.of("src/main/resources").resolve(egg), containment.resolve(egg));
		}
		copy(animations.resolve("animations/entity/player/canned_enkephalin.animation.json"),
				containment.resolve("data/containment/animations/player/canned_enkephalin.animation.json"));
		exportStationDefinitions(containment);
	}

	private static void exportStationDefinitions(Path containment) throws IOException {
		for (var block : STATIONS) {
			for (var folder : List.of("items", "blockstates")) {
				if (block.equals("containment_gate_part") && folder.equals("items")) continue;
				var path = CONTAINMENT.resolve(folder).resolve(block + ".json");
				copy(GENERATED.resolve(path), containment.resolve(path));
			}
		}
		for (var tool : TOOLS) {
			var path = CONTAINMENT.resolve("items").resolve(tool + ".json");
			copy(GENERATED.resolve(path), containment.resolve(path));
		}
		var carrier = Path.of("data/containment/recipe/anomaly_trace_carrier.json");
		copy(GENERATED.resolve(carrier), containment.resolve(carrier));
		for (var tag : List.of("doors", "mineable/pickaxe")) {
			var path = Path.of("data/minecraft/tags/block/" + tag + ".json");
			var definition = read(path);
			definition.getAsJsonArray("values").asList().removeIf(value -> !STATIONS.contains(value.getAsString().replace("containment:", "")));
			write(containment.resolve(path), definition);
		}
	}

	private static void mainAsset(Path owner, String path) throws IOException {
		var relative = (owner.endsWith("SeedOfLight") ? SEED : CONTAINMENT).resolve(path);
		copy(Path.of("src/main/resources").resolve(relative), owner.resolve(relative));
	}

	private static void combatResources(Path equipment, Path seed) throws IOException {
		for (var layer : List.of("rationality", "rationality1", "rationality2", "physics", "spirit", "erosion", "the_soul")) {
			mainAsset(seed, "textures/gui/filter/" + layer + ".png");
		}
		for (var tag : List.of("c/tags/item/tools/crossbow", "ego_equipment/tags/item/weapon_type/crossbow",
				"minecraft/tags/item/enchantable/crossbow")) {
			var file = Path.of("data", tag + ".json");
			copy(GENERATED.resolve(file), equipment.resolve(file));
		}
	}

	private static void encounterResources(Path containment) throws IOException {
		spawnEgg(containment, CONTAINMENT, "sweeper");
		particles(containment, List.of("simple_short_slash", "simple_long_slash", "simple_double_slash", "short_smoke", "blood"));
		var geometry = Path.of("geckolib/models/entity/sweeper_a_corpse.geo.json");
		copy(Path.of("src/main/resources/data/containment").resolve(geometry), containment.resolve(CONTAINMENT).resolve(geometry));
		mainAsset(containment, "geckolib/textures/entity/sweeper_a_corpse.png");
		mainAsset(containment, "geckolib/textures/entity/sweeper_a_corpse_glowmask.png");
	}

	private static void spawnEgg(Path owner, Path assets, String profile) throws IOException {
		var name = profile + "_spawn_egg.json";
		var item = assets.resolve("items").resolve(name);
		var model = assets.resolve("models/item").resolve(name);
		write(owner.resolve(item), read(item));
		var definition = read(model);
		write(owner.resolve(model), definition);
		var texture = definition.getAsJsonObject("textures").get("layer0").getAsString();
		if (texture.startsWith(assets.getFileName() + ":")) {
			var file = asset("textures", texture, ".png");
			copy(Path.of("src/main/resources").resolve(file), owner.resolve(file));
		}
	}

	private static JsonObject enkephalinSounds() throws IOException {
		var file = Path.of("../Containment/src/sounds/enkephalin.json");
		var sounds = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		if (!sounds.keySet().equals(Set.of("enkephalin.drink", "enkephalin.drink_up", "enkephalin.open"))) {
			throw new IOException("Unexpected enkephalin sound catalog: " + file);
		}
		return sounds;
	}

	private static void sounds(Path owner, Predicate<String> accepts) throws IOException {
		var path = ASSETS.resolve("sounds.json");
		var source = read(path);
		var catalog = owner.endsWith("Containment") ? enkephalinSounds() : new JsonObject();
		var files = new LinkedHashSet<Path>();
		for (var key : source.keySet().stream().filter(accepts).sorted().toList()) {
			var event = source.getAsJsonObject(key);
			catalog.add(key, event);
			for (var entry : event.getAsJsonArray("sounds")) {
				var id = entry.isJsonObject() ? entry.getAsJsonObject().get("name").getAsString() : entry.getAsString();
				if (!id.matches("(?:lobecorp|ego_equipment|containment):[a-z0-9_]+(?:[./][a-z0-9_]+)*")) throw new IllegalArgumentException(id);

				var parts = id.split(":", 2);
				files.add(Path.of("assets", parts[0], "sounds", parts[1] + ".ogg"));
			}
		}
		for (var file : files) {
			copy(Path.of("src/main/resources").resolve(file), owner.resolve(file));
		}
		write(owner.resolve(owner.endsWith("EGO-Equipment") ? EQUIPMENT.resolve("sounds.json") : CONTAINMENT.resolve("sounds.json")), catalog);
	}

	private static void exportQueenAtlas(Path owner) throws IOException {
		var star = new JsonObject();
		star.addProperty("type", "minecraft:single");
		star.addProperty("resource", "minecraft:item/nether_star");
		star.addProperty("sprite", "ego_abnormalities:queen_convergent_star");
		var sources = new JsonArray();
		sources.add(star);
		var atlas = new JsonObject();
		atlas.add("sources", sources);
		write(owner.resolve("assets/minecraft/atlases/particles.json"), atlas);
	}

	private static void queenParticles(Path owner) throws IOException {
		exportQueenAtlas(owner);
		var assets = owner.resolve("assets/ego_abnormalities");
		var folder = "the_queen_of_hatred/";
		for (var name : List.of("laser_tail", "magic_circle", "shock_wave")) {
			var file = folder + name + ".png";
			copy(Path.of("resources/ldlib2/assets/lobecorp").resolve(file), assets.resolve("textures/particle").resolve(file));
		}
		for (var name : List.of("laser", "channel_laser", "magic_circle", "convergent")) {
			var textures = new JsonArray();
			if (name.equals("convergent")) {
				textures.add("ego_abnormalities:queen_convergent_star");
			}
			var texture = switch (name) {
				case "convergent" -> "shock_wave";
				case "magic_circle" -> "magic_circle";
				default -> "laser_tail";
			};
			textures.add("ego_abnormalities:" + folder + texture);
			var definition = new JsonObject();
			definition.add("textures", textures);
			write(assets.resolve("particles/queen_" + name + ".json"), definition);
		}
	}

	private static void particles(Path owner, List<String> types) throws IOException {
		var files = new LinkedHashSet<Path>();
		for (var type : types) {
			var path = (owner.endsWith("EGO-Equipment") ? EQUIPMENT : CONTAINMENT).resolve("particles/" + type + ".json");
			var definition = read(path);
			var textures = definition.getAsJsonArray("textures");
			copy(GENERATED.resolve(path), owner.resolve(path));
			for (var entry : textures) {
				if (!entry.getAsString().startsWith("minecraft:")) {
					files.add(asset("textures/particle", entry.getAsString(), ".png"));
				}
			}
		}
		for (var file : files) {
			copy(Path.of("src/main/resources").resolve(file), owner.resolve(file));
		}
	}

	private static void exportShaders(Path seed) throws IOException {
		var source = Path.of("src/main/resources").resolve(ASSETS).resolve("shaders");
		var target = seed.resolve("assets/seed_of_light/shaders");
		for (var shader : List.of("include/sdf_volume.glsl", "include/horde_data.glsl", "include/horde_split.glsl")) {
			copy(source.resolve(shader), target.resolve(shader));
		}
	}

	private static void exportStatusHud(Path seed) throws IOException {
		var source = Path.of("src/main/resources");
		var sprites = SEED.resolve("textures/gui/sprites");
		for (var folder : List.of("hud/bar", "newhud/bar")) {
			try (var paths = Files.walk(source.resolve(sprites).resolve(folder))) {
				for (var file : paths.filter(Files::isRegularFile).toList()) {
					var name = file.getFileName().toString();
					if (name.equals("null.png") || name.equals("null.png.mcmeta")) continue;
					if (name.endsWith(".png") || name.endsWith(".png.mcmeta")) {
						copy(file, seed.resolve(source.relativize(file)));
					}
				}
			}
		}
		for (var path : List.of(sprites.resolve("newhud/avatar_box.png"), SEED.resolve("shaders/core/avatar_grayscale.fsh"))) {
			copy(source.resolve(path), seed.resolve(path));
		}
	}

	private static boolean geometry(Path owner, String group, String id) throws IOException {
		var root = Path.of("src/main/resources");
		var assets = group.equals("curio") ? GIFTS : owner.endsWith("EGO-Equipment") ? EQUIPMENT : CONTAINMENT;
		var path = assets.resolve("geckolib");
		var data = root.resolve("data").resolve(assets.getFileName()).resolve("geckolib");
		var texture = path.resolve("textures/" + group + "/" + id + ".png");
		var model = path.resolve("models/" + group + "/" + id + ".geo.json");
		var source = root.resolve(model);
		if (!Files.isRegularFile(source)) {
			source = data.resolve("models/" + group + "/" + id + ".geo.json");
		}
		if (!Files.isRegularFile(source) || !Files.isRegularFile(root.resolve(texture))) return false;
		copy(source, owner.resolve(model));
		copy(root.resolve(texture), owner.resolve(texture));
		var motion = path.resolve("animations/" + group + "/" + id + ".animation.json");
		var animation = root.resolve(motion);
		if (!Files.isRegularFile(animation)) {
			animation = data.resolve("animations/" + group + "/" + id + ".animation.json");
		}
		if (Files.isRegularFile(animation)) copy(animation, owner.resolve(motion));
		return true;
	}

	private static void stationLanguage(Path owner, String locale, JsonObject source) throws IOException {
		var entries = new JsonObject();
		stationItems(entries, source);
		boolean chinese = locale.equals("zh_cn");
		entries.addProperty("containment.configuration.death_attribute_penalty", chinese ? "死亡四德损失比例" : "Virtue loss on death");
		entries.addProperty("containment.configuration.death_attribute_penalty.tooltip", chinese
				? "死亡后扣除四德基础值的比例。设为 0 可保留全部基础值。"
				: "Fraction of base virtue points lost on death. Set to 0 to keep all base points.");
		entries.addProperty("containment.configuration.emergency_settled_energy_penalty", chinese ? "紧急终止扣除能源" : "Emergency shutdown cost");
		entries.addProperty("containment.configuration.emergency_settled_energy_penalty.tooltip", chinese
				? "紧急终止班次时扣除的已结算能源，最多扣至零。"
				: "Settled energy lost on emergency shutdown, limited to the current balance.");
		entries.addProperty("challenge.containment.special_archive.memory", chinese ? "回忆档案" : "Memory archive");
		entries.addProperty("challenge.containment.special_archive.trace", chinese ? "痕迹追踪 · 消耗 1 个痕迹载体" : "Trace archive • 1 trace carrier");
		entries.addProperty("challenge.containment.special_archive.mirror", chinese ? "镜世界挑战" : "Mirror challenge");
		for (var key : List.of("key.category.containment.containment", "key.containment.containment.work", "hud.containment.containment.instinct",
				"hud.containment.containment.insight", "hud.containment.containment.attachment", "hud.containment.containment.repression")) {
			entries.addProperty(key, source.get(key).getAsString());
		}
		for (var key : List.of("key.containment.conductor.toggle", "screen.containment.conductor.title", "screen.containment.conductor.attack",
				"screen.containment.conductor.release", "screen.containment.conductor.move", "screen.containment.conductor.order_return",
				"screen.containment.conductor.stop")) {
			entries.addProperty(key, source.get(key).getAsString());
		}
		for (var effect : List.of("skin_prophecy", "must_be_happy", "happiness_exhaustion", "behavior_adjustment")) {
			var key = "effect.containment." + effect;
			entries.addProperty(key, source.get(key).getAsString());
		}
		entries.addProperty("effect.containment.research_notes", source.get("entity.ego_abnormalities.notes_from_a_crazed_researcher").getAsString());
		for (var key : List.of("key.category.containment.conductor", "key.containment.conductor.rotate_left", "key.containment.conductor.rotate_right",
				"key.containment.conductor.follow")) {
			entries.addProperty(key, source.get(key).getAsString());
		}
		stationLabels(entries, locale);
		entries.addProperty("commands.containment.challenge.empty", chinese ? "当前没有活动挑战。" : "No active challenges.");
		entries.addProperty("commands.containment.challenge.entry", chinese ? "%s %s，已进行 %s 刻" : "%s %s, active for %s ticks");
		entries.addProperty("commands.containment.encounter.stats", chinese ? "活动遭遇共 %s 个。" : "%s active encounters.");
		entries.addProperty("commands.containment.horde.stats", chinese ? "活动浪潮共 %s 个，其中融毁考验 %s 个。" : "%s active hordes, including %s ordeals.");
		entries.addProperty("containment.configuration.migration_cooldown", chinese ? "迁移冷却" : "Relocation cooldown");
		entries.addProperty("containment.configuration.migration_cooldown.tooltip", chinese ? "从封存时起到允许再次封存的游戏刻数。" : "Ticks between sealing a specimen and allowing it to be sealed again.");
		entries.addProperty("containment.configuration.meltdown_interval_ticks", chinese ? "融毁间隔" : "Meltdown interval");
		entries.addProperty("containment.configuration.meltdown_interval_ticks.tooltip", chinese ? "两轮融毁之间的游戏刻数。" : "Ticks between meltdowns.");
		entries.addProperty("containment.configuration.meltdown_duration_ticks", chinese ? "融毁时限" : "Meltdown duration");
		entries.addProperty("containment.configuration.meltdown_duration_ticks.tooltip", chinese ? "每轮融毁允许处理的游戏刻数。" : "Ticks available to resolve each meltdown.");
		entries.addProperty("containment.configuration.meltdown_energy_penalty", chinese ? "融毁能源扣罚" : "Meltdown energy penalty");
		entries.addProperty("containment.configuration.meltdown_energy_penalty.tooltip", chinese ? "融毁处理失败时扣除的能源。" : "Energy lost when a meltdown expires.");
		entries.addProperty("containment.configuration.extraction_cost", chinese ? "提取费用" : "Extraction cost");
		entries.addProperty("containment.configuration.extraction_cost.tooltip", chinese ? "提取休眠卵所需的能源。" : "Energy required to extract a dormant egg.");
		entries.addProperty("containment.configuration.enable_meltdown_ordeals", chinese ? "启用融毁考验" : "Enable meltdown ordeals");
		entries.addProperty("containment.configuration.enable_meltdown_ordeals.tooltip", chinese ? "融毁达到指定轮次时允许触发考验。" : "Allow an ordeal when the meltdown threshold is reached.");
		entries.addProperty("containment.configuration.ordeal_meltdown_threshold", chinese ? "考验触发轮次" : "Ordeal threshold");
		entries.addProperty("containment.configuration.ordeal_meltdown_threshold.tooltip", chinese ? "触发考验所需的融毁轮次。" : "Meltdown rounds required to trigger an ordeal.");
		entries.addProperty("containment.configuration.auto_recontain", chinese ? "镇压后自动回收" : "Automatic recontainment");
		entries.addProperty("containment.configuration.auto_recontain.tooltip", chinese ? "镇压出逃标本后在有效原核心中等待复活。原核心失效时在死亡位置掉落休眠卵。" : "Revive a suppressed escapee at its original core, or drop a dormant egg at the death site if the core is gone.");
		entries.addProperty("station.containment.unlock_species", chinese ? "解锁 %s 的下一阶段（%s 研究点）" : "Unlock next stage for %s (%s research points)");
		entries.addProperty("station.containment.disclosed", chinese ? "已公开档案 · %s" : "Disclosed archive · %s");
		encounterLanguage(entries, source, chinese);
		appendOwnedLanguage(owner, locale, entries);
		entries.addProperty("tag.entity_type.containment.ordeal.indigo", chinese ? "靛蓝色的考验" : "Indigo Ordeal");
		entries.addProperty("tag.entity_type.containment.ordeal.violet", chinese ? "紫罗兰色的考验" : "Violet Ordeal");
		write(owner.resolve("assets/containment/lang").resolve(locale + ".json"), entries);
	}

	private static void stationItems(JsonObject entries, JsonObject source) {
		for (var key : source.keySet()) {
			if (key.matches("abnormality\\.ego_abnormalities\\.[^.]+\\.(code|research\\.[^.]+\\.(title|details|relations))")) {
				entries.add(key, source.get(key));
			}
			if (key.startsWith("sound.containment.entity.violet.") || key.startsWith("entity_skill.containment.fruit_")
					|| key.equals("entity_skill.containment.sweeper_sweep") || key.equals("entity_skill.containment.sweeper_reassemble")
					|| key.matches("(entity|item)\\.containment\\.(fruit_of_understanding|grant_us_love)(_spawn_egg)?")) {
				entries.add(key, source.get(key));
			}
		}
		for (var block : STATIONS) {
			var key = "block.containment." + block;
			entries.addProperty(key, source.get(key).getAsString());
		}
		for (var work : List.of("instinct", "insight", "attachment", "repression", "employee_hire", "employee_assign", "train",
				"visit_disguise", "visit_approve", "visit_reject")) {
			var key = "screen.containment.containment." + work;
			entries.addProperty(key, source.get(key).getAsString());
		}
		for (var tool : TOOLS) {
			var key = "item.containment." + tool;
			entries.addProperty(key, source.get(key).getAsString());
		}
		entries.addProperty("entity.containment.facility_employee", source.get("entity.containment.facility_employee").getAsString());
		entries.add("entity.containment.sweeper", source.get("entity.containment.sweeper"));
		entries.add("entity.containment.abnormality_egg_shell", source.get("entity.containment.abnormality_egg_shell"));
	}

	private static void stationLabels(JsonObject entries, String locale) {
		String[][] labels = {
				{"hire", "招募员工（%s 颗绿宝石）", "Hire employee (%s emeralds)"},
				{"extract", "消耗 %s 能源抽取候选，再次打开后选择", "Spend %s energy; reopen to select"},
				{"exchange", "%s 颗绿宝石兑换休眠卵", "Exchange %s emeralds for an egg"},
				{"trace", "以痕迹载体兑换休眠卵", "Exchange a trace carrier for an egg"},
				{"egg", "休眠卵 · %s", "Dormant egg • %s"}, {"history", "已解锁档案阶段 %s", "Unlocked stages: %s"},
				{"challenge_started", "挑战 %s 已开始，持续 %s 秒。", "Challenge %s started for %s seconds."},
				{"recovering", "等待旧标本恢复。请保持房间封闭，等待关联实体加载。", "Waiting for the previous specimen. Keep the room sealed and allow linked entities to load."},
				{"birds", "终末鸟事件 · 待镇压 %s", "Apocalypse Bird • %s remaining"},
				{"roster", "队员 %s/%s · 点击全选", "Squad %s/%s • All"},
				{"camera_help", "WASD 平移 · Q/E 旋转 · F 跟随 · 滚轮缩放 · 空格复位 · 左拖框选 · 右键移动", "WASD pan • Q/E turn • F follow • Scroll zoom • Space reset • Left-drag to box-select • Right-click to move"},
				{"rejected", "指令未执行，请检查成员、距离和视线", "Check squad, distance and visibility"},
				{"command_move", "移动", "Move"}, {"command_attack", "攻击", "Attack"}, {"command_stop", "停止", "Stop"},
				{"command_return", "返回", "Return"}, {"command_join", "编入", "Join"}, {"command_release", "释放", "Free"},
				{"select_door", "再选同核心的门建立互锁，或重复选中以解绑。", "Select another door on the same core to interlock, or select again to unlink."},
				{"unsealed", "房间不完整或区块未加载", "Room incomplete or chunks unavailable"},
				{"stability", "稳定度 %s%% · 所需等级 %s", "Stability %s%% • Required rating %s"},
				{"meltdown", "%s 融毁剩余 %s 秒", "%s meltdown in %s seconds"},
				{"tool_mode", "工具 %s · 时限 %s 刻", "Tool %s • Limit %s ticks"},
				{"tool_use", "使用工具", "Use tool"}, {"tool_return", "结束使用并归还", "Finish and return tool"},
				{"squad", "附近队员 %s · 瞄准员工或地面按 K", "%s nearby members • Aim at an employee or the ground and press K"},
				{"join", "编入我的队伍", "Add to my squad"}, {"pointed", "当前目标 %s", "Target: %s"},
				{"counter", "逆卡巴拉计数 %s", "Qliphoth counter: %s"}, {"breach", "标本突破收容！", "Containment breached!"},
				{"denied", "仅主管可操作。请检查核心连接与距离。", "Supervisor only. Check the core link and distance."},
				{"selected", "已选核心。右击 32 格内的站点或尚未启用的核心。", "Core selected. Use a station or unused core within 32 blocks."},
				{"unlinked", "未连接。请先选核心，再选择有效的目标。", "No link made. Select the source core and then a valid target."},
				{"linked", "已连接设施。", "Facility connected."},
				{"failed", "操作未完成。请核对房间、标本与资源，重新打开面板。", "Action failed. Check the room, specimen and resources, then reopen the panel."},
				{"success", "操作完成。", "Done."},
				{"energy", "本班能源 %s / %s　可用能源 %s", "Shift energy %s / %s • Balance %s"},
				{"specimen", "标本 %s　研究点 %s", "Specimen %s • Research %s"},
				{"empty", "关好气密门，确保室内只有一个可工作的标本，再在核心登记。", "Close the airlock with exactly one eligible specimen inside, then register it at the core."},
				{"register", "登记标本", "Register specimen"}, {"registered", "已登记标本。", "Specimen registered."},
				{"release", "取消工作并解除登记", "Cancel work and release specimen"},
				{"target", "能源目标", "Energy target"}, {"begin", "开班", "Start shift"}, {"settle", "结算本班", "Settle shift"},
				{"confirm", "紧急结束需输入 STOP", "Type STOP to abort"}, {"terminate", "紧急结束并放弃本班能源", "Abort and discard shift energy"},
				{"no_recipes", "尚无可用蓝图。", "No blueprints available."}, {"craft", "制作 %s", "Make %s"},
				{"cost", "%s　消耗 %s 能源　%s", "%s • %s energy • %s"}, {"stage", "下一阶段 %s　需要 %s 研究点", "Next stage %s • %s research required"},
				{"unlock", "解锁研究阶段", "Unlock next stage"}, {"unavailable", "标本没有可用工作方案。", "No work program for this specimen."},
				{"idle", "请先在总控台开班。", "Start a shift at the console first."}, {"cancel", "取消工作", "Cancel work"},
				{"left", "已提前离室，只结算已产出的箱格。", "Left early. Only processed boxes count."},
				{"stopped", "预约或工作已失效。", "Reservation or work invalidated."},
				{"enter", "在门外 6 格内预约，30 秒内入室关门后开始工作。", "Reserve within 6 blocks of the airlock. Enter and close the door within 30 seconds."},
				{"paused", "暂停中　正 %s　负 %s　共 %s", "Paused • +%s / −%s of %s"}, {"working", "工作中　正 %s　负 %s　共 %s", "Working • +%s / −%s of %s"}
		};
		for (var label : labels) {
			entries.addProperty("station.containment." + label[0], label[locale.equals("zh_cn") ? 1 : 2]);
		}
	}

	private static void encounterLanguage(JsonObject entries, JsonObject source, boolean chinese) {
		String egg = "item.containment.sweeper_spawn_egg";
		entries.add(egg, source.get(egg));
		entries.addProperty("commands.containment.challenge.invalid", chinese ? "未知考验或路线无效" : "Unknown challenge or invalid route");
		entries.addProperty("commands.containment.challenge.launched", chinese ? "已启动考验 %s" : "Started challenge %s");
		entries.addProperty("commands.containment.challenge.stopped", chinese ? "已停止考验 %s" : "Stopped challenge %s");
		entries.addProperty("commands.containment.challenge.unknown", chinese ? "找不到该考验" : "Challenge not found");
		for (var key : List.of("entity_skill.containment.sweeper_attack", "entity_skill.containment.sweeper_leap")) {
			entries.add(key, source.get(key));
		}
		entries.addProperty("entity_skill.containment.warden_sonic_boom", chinese ? "监守者音爆" : "Warden Sonic Boom");
		appendLanguage(entries, source, key -> key.startsWith("sound.containment.entity.sweeper."));
	}

	private static void appendLanguage(JsonObject entries, JsonObject source, Predicate<String> accepts) {
		source.keySet().stream().filter(accepts).sorted().forEach(key -> entries.add(key, source.get(key)));
	}

	private static Path asset(String folder, String id, String extension) {
		if (!id.matches("(lobecorp|ego_curios|ego_equipment|ego_abnormalities|containment|seed_of_light):[a-z0-9_/]+")) throw new IllegalArgumentException(id);

		var parts = id.split(":", 2);
		return Path.of("assets", parts[0], folder, parts[1] + extension);
	}

	private static boolean itemName(String key, Set<String> items) {
		return (key.startsWith("item.ego_equipment.") || key.startsWith("item.ego_curios.")) && items.contains(key.split("\\.", 4)[2]);
	}

	private static void language(Path owner, String locale, JsonObject entries, Predicate<String> accept) throws IOException {
		var result = new JsonObject();
		entries.entrySet().stream().filter(entry -> accept.test(entry.getKey())).forEach(entry -> result.add(entry.getKey(), entry.getValue()));
		String namespace = owner.getFileName().toString().equals("SeedOfLight") ? "seed_of_light"
				: owner.getFileName().toString().toLowerCase(Locale.ROOT).replace('-', '_');
		switch (namespace) {
			case "seed_of_light" -> result.addProperty("commands.seed_of_light.debug", locale.equals("zh_cn")
					? "本进程调试开关  技能=%s  动画=%s  附着=%s" : "Local diagnostics  Skills=%s  Animation=%s  Attachments=%s");
			case "ego_equipment" -> appendLanguage(result, entries, key -> key.startsWith("sound.ego_equipment.item.solemn_lament_weapon.attack."));
			case "ego_abnormalities" -> appendLanguage(result, entries, key -> key.startsWith("item.ego_abnormalities.") && key.endsWith("_spawn_egg")
					&& result.has(key.replace("item.ego_abnormalities.", "entity.ego_abnormalities.").replace("_spawn_egg", "")));
		}
		appendOwnedLanguage(owner, locale, result);
		write(owner.resolve("assets").resolve(namespace).resolve("lang").resolve(locale + ".json"), result);
	}

	private static void appendOwnedLanguage(Path owner, String locale, JsonObject entries) throws IOException {
		var source = Path.of("..").resolve(owner.getFileName()).resolve("src/lang").resolve(locale + ".properties");
		var translations = new Properties();
		try (var reader = Files.newBufferedReader(source)) {
			translations.load(reader);
		}
		for (var key : new TreeSet<>(translations.stringPropertyNames())) {
			if (entries.has(key)) throw new IllegalStateException("Duplicate translation " + key + " in " + source);
			entries.addProperty(key, translations.getProperty(key));
		}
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
