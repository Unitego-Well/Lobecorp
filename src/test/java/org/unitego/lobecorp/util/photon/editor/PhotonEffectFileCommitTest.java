package org.unitego.lobecorp.util.photon.editor;

import com.google.gson.JsonObject;
import com.lowdragmc.photon.client.fx.FXHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.util.photon.editor.automation.PhotonEffectFileUtil;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

public class PhotonEffectFileCommitTest {
	@TempDir
	public Path directory;

	@Test
	public void concurrentCompositionExportsPublishOnlyOneCompleteFile() throws Exception {
		var target = directory.resolve("composition.fxpack");
		var first = Files.writeString(directory.resolve("first.tmp"), "first archive");
		var second = Files.writeString(directory.resolve("second.tmp"), "second archive");
		var start = new CountDownLatch(1);
		try (var writers = Executors.newFixedThreadPool(2)) {
			var firstResult = writers.submit(() -> publishAfter(start, first, target));
			var secondResult = writers.submit(() -> publishAfter(start, second, target));
			start.countDown();
			boolean firstWon = firstResult.get();
			assertNotEquals(firstWon, secondResult.get().booleanValue());
			assertEquals(firstWon ? "first archive" : "second archive", Files.readString(target));
			assertEquals(firstWon ? "second archive" : "first archive", Files.readString(firstWon ? second : first));
		}
	}

	private static boolean publishAfter(CountDownLatch start, Path prepared, Path target) throws Exception {
		start.await();
		try {
			PhotonEffectFileUtil.publishNew(prepared, target);
			return true;
		} catch (FileAlreadyExistsException occupied) {
			return false;
		}
	}

	@Test
	public void exportingOutsideTheResourceTreeKeepsTheNativeCacheGeneration() throws IOException {
		var file = Files.write(directory.resolve("workspace.fx"), new byte[]{1});
		int generation = FXHelper.generation();
		PhotonEffectFileUtil.refreshExportedDefinition(file);
		assertEquals(generation, FXHelper.generation());
	}

	@Test
	public void successfulWriteRemainsSuccessfulWhenEditorAndSnapshotUpdatesFail() {
		var target = directory.resolve("project.fxproj");
		var receipt = PhotonEffectFileUtil.savedReceipt("fixture", "r7", target, () -> {
			throw new IllegalStateException("编辑器关闭");
		}, () -> {
			throw new IllegalStateException("状态已改变");
		});
		assertEquals(target.toString(), receipt.get("savedPath").getAsString());
		assertEquals("r7", receipt.get("revision").getAsString());
		assertEquals("fixture", receipt.get("projectId").getAsString());
		assertFalse(receipt.get("snapshotIncluded").getAsBoolean());
		assertEquals(2, receipt.getAsJsonArray("warnings").size());
	}

	@Test
	public void fullAndCompactSaveResponsesPreserveTheirContracts() {
		var target = directory.resolve("project.fxproj");
		var receipt = PhotonEffectFileUtil.savedReceipt("fixture", "r8", target, () -> {}, null);
		assertFalse(receipt.get("snapshotIncluded").getAsBoolean());
		assertFalse(receipt.has("snapshotSnbt"));
		var full = new JsonObject();
		full.addProperty("snapshotIncluded", true);
		full.addProperty("snapshotSnbt", "{}");
		var result = PhotonEffectFileUtil.savedReceipt("fixture", "r8", target, () -> {}, () -> full);
		assertEquals("{}", result.get("snapshotSnbt").getAsString());
		assertEquals(target.toString(), result.get("savedPath").getAsString());
		assertTrue(result.getAsJsonArray("warnings").isEmpty());
	}
}
