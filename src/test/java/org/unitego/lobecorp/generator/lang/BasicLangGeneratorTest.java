package org.unitego.lobecorp.generator.lang;

import net.minecraft.data.PackOutput;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.unitego.lobecorp.registry.translation.LangHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BasicLangGeneratorTest {
	@TempDir
	public Path project;
	private final Map<String, String> entries = new LinkedHashMap<>();
	private Path file;
	private BasicLangGenerator generator;

	@BeforeEach
	public void setUp() throws IOException {
		Files.createFile(project.resolve("settings.gradle.kts"));
		file = Files.createDirectory(project.resolve("lang")).resolve("en_us.json");
		var output = new PackOutput(project.resolve("src/generated/resources"));
		generator = new BasicLangGenerator(output, "test", LangHandler.EN_US) {
			@Override
			@NullMarked
			public void add(String key, String value) {
				entries.put(key, value);
			}
		};
	}

	@Test
	public void readsProjectInputAndPreservesFormattingArguments() throws IOException {
		var runLang = Files.createDirectories(project.resolve("run/lang"));
		Files.writeString(runLang.resolve("en_us.json"), "{\"sample\":\"wrong source\"}");
		Files.writeString(file, """
				{"sample":"%1$s restores %2$d points (5%).\\n原文"}
				""");

		generator.mergeManualEntries();

		assertEquals(Map.of("sample", "%1$s restores %2$d points (5%).\n原文"), entries);
	}

	@ParameterizedTest
	@ValueSource(strings = {"\"later\": 4", "\"later\": [\"wrong\"]", "\"first\": \"duplicate\""})
	public void rejectsInvalidInputsBeforePublishingEarlierEntries(String laterEntry) throws IOException {
		Files.writeString(file, "{\"first\":\"valid\", " + laterEntry + "}");

		var failure = assertThrows(IllegalStateException.class, generator::mergeManualEntries);

		assertTrue(failure.getMessage().contains(file.toString()));
		assertTrue(entries.isEmpty());
	}

	@Test
	public void missingOptionalInputLeavesTheProviderEmpty() {
		generator.mergeManualEntries();

		assertTrue(entries.isEmpty());
	}

	@Test
	public void registeredTextIsRetainedWhenAnotherDeclarationConflicts() {
		var english = new LangHandler.LangSet();
		english.add("skill.normal_attack", "Attack");
		english.add("skill.normal_attack", "Attack");

		assertThrows(IllegalStateException.class, () -> english.add("skill.normal_attack", "Wrong text"));
		assertEquals(Map.of("skill.normal_attack", "Attack"), english.translations());
	}
}
