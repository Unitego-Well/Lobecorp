package org.unitego.lobecorp.util.photon.compat;

import org.unitego.lobecorp.client.photon.resource.PhotonResourceDocument;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceInspection;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceLimits;

import java.io.IOException;
import java.util.*;

/// 只在调用方明确给出的来源集合内解析；同名各版本保留，首个来源为本报告声明的优先项。
public class PhotonResourceDependencyUtil {
	private static final List<String> FILE_SUFFIXES = List.of(".png", ".obj", ".gltf", ".glb", ".json", ".nbt", ".fx", ".mfx", ".vsh", ".fsh", ".glsl", ".ogg");

	/// 包内逻辑路径由ZIP条目决定，目录文件的逻辑路径由调用方显式声明。
	public static List<Source> sources(PhotonResourceDocument document, String logicalPath) {
		var result = new ArrayList<Source>();
		if (document.entries().isEmpty()) {
			result.add(new Source(normalize(logicalPath), document.origin(), document.sha256(), document));
		} else {
			for (var entry : document.entries()) {
				var origin = entry.origin();
				int separator = origin.lastIndexOf("!/");
				result.addAll(sources(entry, separator < 0 ? logicalPath : origin.substring(separator + 2)));
			}
		}

		return List.copyOf(result);
	}

	public static Report resolve(List<Source> sources, List<String> roots, PhotonResourceLimits limits) throws IOException {
		var versions = new LinkedHashMap<String, List<Source>>();
		for (var source : sources) {
			versions.computeIfAbsent(normalize(source.key()), _ -> new ArrayList<>()).add(source);
			if (versions.size() > limits.entries()) {
				throw new IOException("依赖图超出节点预算。");
			}
		}

		var edges = new ArrayList<Edge>();
		var unclassified = new ArrayList<Edge>();
		var reachable = new LinkedHashSet<String>();
		var pending = new ArrayDeque<String>();
		roots.forEach(root -> pending.add(normalize(root)));
		boolean closed = true;
		while (!pending.isEmpty()) {
			var key = pending.removeFirst();
			if (!reachable.add(key)) {
				continue;
			}
			var candidates = versions.get(key);
			if (candidates == null) {
				edges.add(new Edge(key, "", key, "missing_root", List.of()));
				closed = false;
				continue;
			}

			var report = PhotonResourceInspection.inspect(candidates.getFirst().document(), limits);
			for (var reference : report.references()) {
				var role = role(key, reference);
				if (role == Role.METADATA) {
					continue;
				}
				if (edges.size() + unclassified.size() >= limits.jsonNodes()) {
					throw new IOException("依赖图超出引用预算。");
				}
				if (role == Role.UNKNOWN) {
					unclassified.add(new Edge(key, reference.path(), reference.value(), "unclassified", List.of()));
					continue;
				}
				var matches = candidates(reference, role, versions);
				String status = reference.value().startsWith("built-in(") ? "builtin_unverified"
						: matches.size() == 1 ? "resolved" : matches.isEmpty() ? "unresolved" : "ambiguous";
				edges.add(new Edge(key, reference.path(), reference.value(), status, matches));
				if (status.equals("resolved")) {
					pending.add(matches.getFirst());
				} else {
					closed = false;
				}
			}
		}

		var cycles = cycles(edges, limits.depth());
		return new Report(versions, edges, reachable, cycles, closed && cycles.isEmpty(), unclassified);
	}

	private static Role role(String document, PhotonResourceInspection.Value reference) {
		var path = reference.path();
		var value = reference.value();
		var field = path.substring(path.lastIndexOf('/') + 1);
		if (document.contains("/shaders/core/")) {
			if (path.equals("/vertex")) {
				return Role.VERTEX;
			}
			if (path.equals("/fragment")) {
				return Role.FRAGMENT;
			}
		}
		return switch (field) {
			case "type", "name", "id", "label", "description", "channel", "animation" -> Role.METADATA;
			case "fx", "effectId", "fxLocation" -> Role.EFFECT;
			case "shader", "shaderLocation" -> Role.SHADER;
			case "texture", "material", "mesh", "model" -> Role.ASSET;
			default -> value.startsWith("file(") || value.startsWith("built-in(") || path.contains("/assetDependencies/")
					|| FILE_SUFFIXES.stream().anyMatch(value::endsWith) ? Role.ASSET : Role.UNKNOWN;
		};
	}

	private static List<String> candidates(PhotonResourceInspection.Value reference, Role role, Map<String, List<Source>> versions) {
		String text = reference.value();
		if (text.startsWith("built-in(")) {
			return List.of();
		}
		boolean libraryFile = text.startsWith("file(");
		if (libraryFile) {
			if (!text.endsWith(")")) {
				return List.of();
			}
			text = text.substring(5, text.length() - 1);
			if (text.indexOf(':') >= 0) {
				return List.of();
			}
		}
		try {
			var keys = new LinkedHashSet<String>();
			keys.add(normalize(text));
			int colon = text.indexOf(':');
			if (!libraryFile) {
				String namespace = colon > 0 ? text.substring(0, colon) : "minecraft";
				String path = text.substring(colon + 1);
				keys.add(normalize("assets/" + namespace + "/" + path));
				if (role == Role.EFFECT) {
					keys.add(normalize("assets/" + namespace + "/fx/" + path + ".fx"));
					keys.add(normalize("assets/" + namespace + "/fx/" + path + ".mfx"));
				} else if (role == Role.SHADER || role == Role.VERTEX || role == Role.FRAGMENT) {
					keys.add(normalize("assets/" + namespace + "/shaders/core/" + path + role.suffix));
				}
			}

			return keys.stream().filter(versions::containsKey).toList();
		} catch (IllegalArgumentException invalid) {
			// 引用来自原始资源；保留为未解析边，不让越界路径中断整份来源报告。
			return List.of();
		}
	}

	private static List<List<String>> cycles(List<Edge> edges, int maxDepth) throws IOException {
		var graph = new LinkedHashMap<String, List<String>>();
		for (var edge : edges) {
			if (edge.status().equals("resolved")) {
				graph.computeIfAbsent(edge.from(), _ -> new ArrayList<>()).add(edge.candidates().getFirst());
			}
		}
		var result = new ArrayList<List<String>>();
		var visited = new LinkedHashSet<String>();
		for (var key : graph.keySet()) {
			visit(key, graph, visited, new ArrayList<>(), result, maxDepth);
		}
		return List.copyOf(result);
	}

	private static void visit(String key, Map<String, List<String>> graph, Set<String> visited,
	                          List<String> path, List<List<String>> cycles, int maxDepth) throws IOException {
		int previous = path.indexOf(key);
		if (previous >= 0) {
			var cycle = new ArrayList<>(path.subList(previous, path.size()));
			cycle.add(key);
			cycles.add(cycle);
			return;
		}
		if (!visited.add(key)) {
			return;
		}
		if (path.size() >= maxDepth) {
			throw new IOException("依赖图超过深度预算。");
		}
		path.add(key);
		for (var child : graph.getOrDefault(key, List.of())) {
			visit(child, graph, visited, path, cycles, maxDepth);
		}
		path.removeLast();
	}

	public static String normalize(String key) {
		var result = key.replace('\\', '/');
		if (result.isEmpty() || result.startsWith("/") || result.contains("//") || result.indexOf(0) >= 0
				|| List.of(result.split("/")).contains("..")) {
			throw new IllegalArgumentException("资源逻辑路径无效：" + key);
		}
		return result;
	}

	public record Source(String key, String origin, String sha256, PhotonResourceDocument document) {
	}

	public record Edge(String from, String path, String reference, String status, List<String> candidates) {
		public Edge {
			candidates = List.copyOf(candidates);
		}
	}

	public record Report(Map<String, List<Source>> versions, List<Edge> edges, Set<String> reachable,
	                     List<List<String>> cycles, boolean closed, List<Edge> unclassified) {
		public Report {
			var copied = new LinkedHashMap<String, List<Source>>();
			versions.forEach((key, value) -> copied.put(key, List.copyOf(value)));
			versions = Collections.unmodifiableMap(copied);
			edges = List.copyOf(edges);
			reachable = Set.copyOf(reachable);
			cycles = cycles.stream().map(List::copyOf).toList();
			unclassified = List.copyOf(unclassified);
		}
	}

	private enum Role {
		METADATA(""), UNKNOWN(""), ASSET(""), EFFECT(""), SHADER(".json"), VERTEX(".vsh"), FRAGMENT(".fsh");

		private final String suffix;

		Role(String suffix) {
			this.suffix = suffix;
		}
	}
}
