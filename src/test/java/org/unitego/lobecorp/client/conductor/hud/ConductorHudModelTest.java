package org.unitego.lobecorp.client.conductor.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.conductor.data.ConductorData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ConductorHudModelTest {
	@Test
	public void preferenceWritesReplaceTheOldFileAndReportFailedReplacements(@TempDir Path directory) throws IOException {
		var preferences = new ConductorHudPreferences();
		Path path = directory.resolve("preferences.properties");
		preferences.write(path);
		preferences.formationMode = ConductorData.FormationMode.UNIFORM;
		preferences.write(path);
		var values = new Properties();
		try (var reader = Files.newBufferedReader(path)) {
			values.load(reader);
		}
		assertEquals("UNIFORM", values.getProperty("formationMode"));

		Path blocked = Files.createDirectory(directory.resolve("blocked"));
		Path existing = Files.writeString(blocked.resolve("existing"), "original");
		assertThrows(IOException.class, () -> preferences.write(blocked));
		assertEquals("original", Files.readString(existing));
		try (var files = Files.list(directory)) {
			assertEquals(Set.of(path, blocked), Set.copyOf(files.toList()));
		}
	}

	@Test
	public void transientClearKeepsPreferencesAndDropsDisplayState() {
		var preferences = new ConductorHudPreferences();
		preferences.rosterCollapsed = true;
		preferences.skillsCollapsed = false;
		preferences.reduceMotion = true;
		preferences.formationMode = ConductorData.FormationMode.UNIFORM;
		var model = new ConductorHudModel(preferences);
		var member = UUID.randomUUID();
		model.setFocused(member);
		model.selectTeam("red");
		model.setRosterMembers(List.of(member));
		model.setRosterSearch("query");
		model.setTeamDropdown(true);

		model.clearTransient();

		assertNull(model.focused());
		assertEquals("", model.teamSelection());
		assertTrue(model.rosterMembers().isEmpty());
		assertEquals("", model.rosterSearch());
		assertFalse(model.teamDropdown());
		assertTrue(model.reducedMotion());
		assertEquals(ConductorData.FormationMode.UNIFORM, model.formationMode());
	}

	@Test
	public void teamNamesCacheFollowsRevisionOnly() {
		var model = new ConductorHudModel(new ConductorHudPreferences());
		var first = model.teams(1, () -> Set.of("b", "a"));
		var same = model.teams(1, () -> Set.of("c"));
		var next = model.teams(2, () -> Set.of("d", "c"));

		assertEquals(List.of("a", "b"), first);
		assertEquals(first, same);
		assertEquals(List.of("c", "d"), next);
	}
}
