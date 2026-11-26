package org.unitego.lobecorp.animation.resource;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class AnimationDataPackProjection {
	private static final String CLIENT_PREFIX = "geckolib/";
	private static final String DATA_PREFIX = "geckolib/";
	private static volatile @Nullable Map<Identifier, byte[]> snapshot;
	private static final PackLocationInfo LOCATION = new PackLocationInfo("lobecorp_animation_data",
			Component.literal("Lobecorp animation data"), PackSource.DEFAULT, Optional.empty());

	public static @Nullable Map<Identifier, byte[]> replace(@Nullable Map<Identifier, byte[]> next) {
		var previous = snapshot;
		snapshot = next;
		return previous;
	}

	public static Map<Identifier, byte[]> prepare(Path gameDirectory) throws IOException {
		var result = new LinkedHashMap<Identifier, byte[]>();
		var builtin = ModList.get().getModFileById(Lobecorp.NAMESPACE).getFile().getContents();
		for (var root : builtin.getContentRoots()) {
			read(root.resolve("data/lobecorp/geckolib"), result);
		}
		var directory = gameDirectory.resolve("datapacks");
		if (Files.isDirectory(directory)) {
			try (var entries = Files.list(directory)) {
				for (var pack : entries.sorted().toList()) {
					if (Files.isDirectory(pack) && Files.isRegularFile(pack.resolve("pack.mcmeta"))) {
						read(pack.resolve("data/lobecorp/geckolib"), result);
					} else if (Files.isRegularFile(pack) && pack.toString().endsWith(".zip")) {
						try (var archive = FileSystems.newFileSystem(pack)) {
							if (Files.isRegularFile(archive.getPath("/pack.mcmeta"))) {
								read(archive.getPath("/data/lobecorp/geckolib"), result);
							}
						}
					}
				}
			}
		}
		return Map.copyOf(result);
	}

	private static void read(Path root, Map<Identifier, byte[]> result) throws IOException {
		if (!Files.isDirectory(root)) {
			return;
		}
		try (var paths = Files.walk(root)) {
			for (var file : paths.filter(Files::isRegularFile).sorted().toList()) {
				String path = CLIENT_PREFIX + root.relativize(file).toString().replace('\\', '/');
				boolean model = path.startsWith("geckolib/models/") && path.endsWith(".geo.json");
				if (!model && !(path.startsWith("geckolib/animations/") && path.endsWith(".animation.json"))) {
					continue;
				}
				var bytes = Files.readAllBytes(file);
				try {
					var json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
					var contents = json.get(model ? "minecraft:geometry" : "animations");
					if (contents == null || (model ? !contents.isJsonArray() || contents.getAsJsonArray().isEmpty()
							: !contents.isJsonObject() || contents.getAsJsonObject().isEmpty())) {
						throw new IllegalArgumentException("Missing or empty animation resource contents");
					}
					result.put(Lobecorp.id(path), bytes);
				} catch (RuntimeException exception) {
					throw new IOException("Invalid animation resource: " + file, exception);
				}
			}
		}
	}

	public static List<PackResources> install(PackType type, List<PackResources> packs) {
		if (type != PackType.CLIENT_RESOURCES) {
			return packs;
		}
		var result = new ArrayList<PackResources>(packs.size() * 2);
		var prepared = snapshot;
		if (prepared == null) {
			try {
				prepared = prepare(FMLPaths.GAMEDIR.get());
				snapshot = prepared;
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}
		for (var pack : packs) {
			if (pack.getNamespaces(PackType.SERVER_DATA).contains(Lobecorp.NAMESPACE)) {
				result.add(new Projection(pack));
			}
		}
		result.add(new SnapshotPack(prepared));
		result.addAll(packs);
		return result;
	}

	private record SnapshotPack(Map<Identifier, byte[]> entries) implements PackResources {
		public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
			return null;
		}

		public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier id) {
			var bytes = type == PackType.CLIENT_RESOURCES ? entries.get(id) : null;
			return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
		}

		public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
			if (type == PackType.CLIENT_RESOURCES) {
				entries.forEach((id, bytes) -> {
					if (id.getNamespace().equals(namespace) && id.getPath().startsWith(directory + "/")) {
						output.accept(id, () -> new ByteArrayInputStream(bytes));
					}
				});
			}
		}

		public Set<String> getNamespaces(PackType type) {
			return type == PackType.CLIENT_RESOURCES ? Set.of(Lobecorp.NAMESPACE) : Set.of();
		}

		public <T> @Nullable T getMetadataSection(MetadataSectionType<T> type) {
			return null;
		}

		public PackLocationInfo location() {
			return LOCATION;
		}

		public void close() {
		}
	}

	private record Projection(PackResources source) implements PackResources {
		@Override
		public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
			return null;
		}

		@Override
		public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier id) {
			if (type != PackType.CLIENT_RESOURCES || !id.getNamespace().equals(Lobecorp.NAMESPACE)
					|| !isAnimationPath(id.getPath())) {
				return null;
			}
			return source.getResource(PackType.SERVER_DATA, id.withPath(DATA_PREFIX + id.getPath().substring(CLIENT_PREFIX.length())));
		}

		@Override
		public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
			if (type == PackType.CLIENT_RESOURCES && namespace.equals(Lobecorp.NAMESPACE) && isAnimationPath(directory)) {
				source.listResources(PackType.SERVER_DATA, namespace, DATA_PREFIX + directory.substring(CLIENT_PREFIX.length()),
						(id, supplier) -> output.accept(id.withPath(CLIENT_PREFIX + id.getPath().substring(DATA_PREFIX.length())), supplier));
			}
		}

		@Override
		public Set<String> getNamespaces(PackType type) {
			return type == PackType.CLIENT_RESOURCES ? Set.of(Lobecorp.NAMESPACE) : Set.of();
		}

		@Override
		public <T> @Nullable T getMetadataSection(MetadataSectionType<T> type) {
			return null;
		}

		@Override
		public PackLocationInfo location() {
			return source.location();
		}

		@Override
		public void close() {
		}
	}

	private static boolean isAnimationPath(String path) {
		return path.equals("geckolib/models") || path.startsWith("geckolib/models/")
				|| path.equals("geckolib/animations") || path.startsWith("geckolib/animations/");
	}
}
