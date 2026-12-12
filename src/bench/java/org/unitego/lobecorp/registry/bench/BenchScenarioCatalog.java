package org.unitego.lobecorp.registry.bench;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zhongbai233.bench.api.ScenarioDescriptor;
import com.zhongbai233.bench.runtime.ScenarioFilter;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

public class BenchScenarioCatalog<F> {
	private static final JsonObject CATALOG = load();
	private final JsonObject scenarios;
	private final BiConsumer<ScenarioDescriptor, F> registrar;
	private final Map<String, Runnable> bindings = new LinkedHashMap<>();

	public BenchScenarioCatalog(String side, BiConsumer<ScenarioDescriptor, F> registrar) {
		scenarios = CATALOG.getAsJsonObject(side);
		this.registrar = registrar;
	}

	private static JsonObject load() {
		var resource = BenchScenarioCatalog.class.getResourceAsStream("/META-INF/lobecorp-bench-scenarios.json");
		try (var reader = new InputStreamReader(Objects.requireNonNull(resource, "缺少 Bench 场景清单"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		}
	}

	private static boolean flag(JsonObject definition, String name) {
		var value = definition.get(name);
		return value != null && value.getAsBoolean();
	}

	public void bind(ScenarioDescriptor descriptor, F factory) {
		if (bindings.putIfAbsent(descriptor.id(), () -> registrar.accept(descriptor, factory)) != null) {
			throw new IllegalStateException("Bench 场景重复登记 " + descriptor.id());
		}
	}

	public void publish() {
		if (!scenarios.keySet().equals(bindings.keySet())) {
			var missing = new LinkedHashSet<>(scenarios.keySet());
			missing.removeAll(bindings.keySet());
			var unlisted = new LinkedHashSet<>(bindings.keySet());
			unlisted.removeAll(scenarios.keySet());
			throw new IllegalStateException("Bench 清单缺少工厂 " + missing + "，工厂缺少清单条目 " + unlisted);
		}

		var requested = System.getProperty("modBench.scenarios", "");
		var filter = ScenarioFilter.parse(requested);
		for (var token : requested.split(",")) {
			var part = ScenarioFilter.parse(token);
			if (part.isRestricted() && bindings.keySet().stream().noneMatch(part::matches)) {
				throw new IllegalArgumentException("当前端没有匹配的 Bench 场景 " + token);
			}
		}

		var selected = new ArrayList<String>();
		var exclusive = new ArrayList<String>();
		for (var id : bindings.keySet()) {
			var definition = scenarios.getAsJsonObject(id);
			boolean included = filter.isRestricted() ? filter.matches(id) : flag(definition, "default");
			if (!included) {
				continue;
			}

			selected.add(id);
			if (flag(definition, "solo") || definition.has("world")) {
				exclusive.add(id);
			}
		}

		if (!exclusive.isEmpty() && (selected.size() != 1 || !selected.getFirst().equals(requested))) {
			throw new IllegalArgumentException("独占场景需要单独启动并传入解析后的 ID " + exclusive);
		}

		selected.forEach(id -> bindings.get(id).run());
	}
}
