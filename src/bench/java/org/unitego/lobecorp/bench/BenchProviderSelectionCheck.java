package org.unitego.lobecorp.bench;

import org.unitego.lobecorp.registry.bench.LobecorpBenchProvider;

import java.util.ArrayList;
import java.util.Set;

public class BenchProviderSelectionCheck {
	public static void main(String[] cases) {
		var provider = new LobecorpBenchProvider();
		for (int offset = 0; offset < cases.length; offset += 3) {
			var side = cases[offset];
			var filter = cases[offset + 1];
			var selection = cases[offset + 2];
			var expected = selection.isEmpty() ? Set.<String>of() : Set.of(selection.split(","));
			if (filter.isEmpty()) {
				System.clearProperty("modBench.scenarios");
			} else {
				System.setProperty("modBench.scenarios", filter);
			}

			var actual = new ArrayList<String>();
			try {
				switch (side) {
					case "server" -> provider.registerServer((descriptor, _) -> actual.add(descriptor.id()));
					case "client" -> provider.registerClient((descriptor, _) -> actual.add(descriptor.id()));
					default -> throw new AssertionError("未知的 Bench 端 " + side);
				}
			} catch (IllegalArgumentException failure) {
				if (expected.isEmpty() && actual.isEmpty()) {
					continue;
				}

				throw new AssertionError(side + " 的筛选被意外拒绝：" + filter, failure);
			}

			if (expected.isEmpty() || actual.size() != expected.size() || !expected.containsAll(actual) || !actual.containsAll(expected)) {
				throw new AssertionError(side + " [" + filter + "] 实际登记 " + actual + "，预期 " + expected);
			}
		}
	}
}
