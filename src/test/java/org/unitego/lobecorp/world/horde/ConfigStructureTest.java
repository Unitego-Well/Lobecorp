package org.unitego.lobecorp.world.horde;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.config.client.*;
import org.unitego.lobecorp.config.server.HordeConfig;
import org.unitego.lobecorp.config.server.ServerConfig;
import org.unitego.seedoflight.api.combat.CombatShields;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ConfigStructureTest {
	@TempDir
	private Path directory;

	@Test
	public void freshFilesRoundTripOnlyTheNewClientAndServerTrees() {
		var clientPath = directory.resolve(ClientConfig.FILE_NAME);
		try (var config = CommentedFileConfig.builder(clientPath).sync().build()) {
			ClientConfig.specification().correct(config);
			config.save();
		}
		try (var config = CommentedFileConfig.builder(clientPath).sync().build()) {
			config.load();
			assertEquals(Boolean.TRUE, config.get("corpseBatch"));
			assertFalse(config.contains("queenCalloutPlacement"));
			assertEquals(1.8d, ((Number) config.get("events.midnight_cleanup.wave.display.rowSpacing")).doubleValue());
			assertFalse(config.contains("horde"));
			assertFalse(config.contains("events.midnight_cleanup.wave.display.corpseBatch"));
		}
		var serverPath = directory.resolve(ServerConfig.FILE_NAME);
		try (var config = CommentedFileConfig.builder(serverPath).sync().build()) {
			ServerConfig.specification().correct(config);
			config.save();
		}
		try (var config = CommentedFileConfig.builder(serverPath).sync().build()) {
			config.load();
			assertEquals(128d, ((Number) config.get("events.midnight_cleanup.wave.width")).doubleValue());
			assertFalse(config.contains("combat.shields"));
			assertFalse(config.contains("events.midnight_cleanup.wave.rowSpacing"));
			assertFalse(config.contains("events.midnight_cleanup.wave.columnSpacing"));
		}
	}

	@Test
	public void clientPathsSeparateCommonCorpseRenderingAndLocalWaveSpacing() {
		ClientConfig.specification();
		assertEquals(List.of("corpseBatch"), ClientConfig.CORPSE_BATCH.getPath());
		assertEquals(List.of("events", "midnight_cleanup", "wave", "display", "rowSpacing"),
				HordeVisualConfig.ROW_SPACING.getPath());
		assertEquals(List.of("events", "midnight_cleanup", "wave", "display", "columnSpacing"),
				HordeVisualConfig.COLUMN_SPACING.getPath());
		assertEquals(List.of("damageParticles", "merge", "mergeRadius"), DamageParticleConfig.MERGE_RADIUS.getPath());
	}

	@Test
	public void hudStyleKeysDefaultsAndEnumClassesAreStable() {
		assertNotNull(ClientConfig.specification());
		assertEquals(List.of("hud", "events", "midnight_cleanup", "timerStyle"), PlayerHudConfig.TIMER_STYLE.getPath());
		assertEquals(HudStyle.DEFAULT, PlayerHudConfig.TIMER_STYLE.getDefault());
		assertEquals(HudStyle.class, PlayerHudConfig.TIMER_STYLE.getSpec().getClazz());
	}

	@Test
	public void hudStyleValuesRoundTripThroughTomlAndOldBooleanIsAbsent() {
		var clientPath = directory.resolve(ClientConfig.FILE_NAME);
		try (var config = CommentedFileConfig.builder(clientPath).sync().build()) {
			ClientConfig.specification().correct(config);
			config.set("hud.events.midnight_cleanup.timerStyle", "NEW");
			config.save();
		}
		try (var config = CommentedFileConfig.builder(clientPath).sync().build()) {
			config.load();
			assertFalse(config.contains("queenCalloutPlacement"));
			assertFalse(config.contains("hud.statusBars"));
			assertFalse(config.contains("hud.filters"));
			assertEquals(HudStyle.NEW, config.getEnum("hud.events.midnight_cleanup.timerStyle", HudStyle.class));
		}
	}

	@Test
	public void localSpacingKeepsItsDefaultAndRejectsInvalidValues() {
		ClientConfig.specification();
		assertEquals(1.8d, HordeVisualConfig.ROW_SPACING.getDefault());
		assertEquals(1.8d, HordeVisualConfig.COLUMN_SPACING.getDefault());
		assertFalse(HordeVisualConfig.ROW_SPACING.getSpec().test(0d));
		assertFalse(HordeVisualConfig.COLUMN_SPACING.getSpec().test(Double.NaN));
	}

	@Test
	public void serverSectionsShareOneSpecAndKeepWorldRulesSeparate() {
		var spec = ServerConfig.specification();
		assertSame(spec, ServerConfig.specification());
		assertEquals("lobecorp-server.toml", ServerConfig.FILE_NAME);
		assertEquals(List.of("combat", "shields", "enable_multi_shield"), CombatShields.MULTIPLE.getPath());
		assertEquals(List.of("events", "midnight_cleanup", "wave", "width"), HordeConfig.WIDTH.getPath());
		assertEquals(List.of("events", "budget", "spawnWorkPerTick"), HordeConfig.WORK_PER_TICK.getPath());
		assertEquals(List.of("events", "network", "bytesPerPlayerTick"), HordeConfig.SEND_BYTES.getPath());
	}
}
