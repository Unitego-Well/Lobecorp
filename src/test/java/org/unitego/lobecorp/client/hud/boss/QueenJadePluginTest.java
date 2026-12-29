package org.unitego.lobecorp.client.hud.boss;

import org.junit.jupiter.api.Test;
import snownee.jade.api.ui.Rect2f;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.constantpool.Utf8Entry;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueenJadePluginTest {
	@Test
	void onlyPositiveOverlapCounts() {
		var box = new Rect2f(176, 0, 75, 25);
		assertTrue(QueenJadePlugin.intersects(box, 128, 14, 171, 10));
		assertFalse(QueenJadePlugin.intersects(box, 128, 25, 171, 10));
		assertFalse(QueenJadePlugin.intersects(box, 251, 14, 65, 10));
		assertTrue(QueenJadePlugin.intersects(box, 250.5F, 14, 65, 10));
		assertFalse(QueenJadePlugin.intersects(box, 92, 25.5F, 243, 13));
	}

	@Test
	void fitBelowTheEntireBarOrSuppressOversizedTooltip() {
		assertEquals(51, QueenJadePlugin.pushDown(49, 25, 240));
		assertEquals(52, QueenJadePlugin.pushDown(49.5F, 25, 77));
		assertEquals(-1, QueenJadePlugin.pushDown(49.5F, 25.5F, 77));
	}

	@Test
	void queenHudDoesNotLinkJade() throws IOException {
		assertNoReference("QueenBossBarHud", "snownee/jade/", "QueenJadePlugin");
	}

	@Test
	void commonPluginDoesNotLinkClientRenderingClasses() throws IOException {
		assertNoReference("QueenJadePlugin", "net/minecraft/client/", "net/neoforged/neoforge/client/", "QueenBossBarHud");
	}

	private void assertNoReference(String name, String... forbidden) throws IOException {
		try (var stream = Objects.requireNonNull(getClass().getResourceAsStream(name + ".class"))) {
			var model = ClassFile.of().parse(stream.readAllBytes());
			for (var entry : model.constantPool()) {
				if (!(entry instanceof Utf8Entry text)) continue;
				for (var dependency : forbidden) {
					assertFalse(text.stringValue().contains(dependency), text::stringValue);
				}
			}
		}
	}
}
