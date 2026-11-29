package org.unitego.lobecorp.client.photon.runtime;

import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorProjectGuardUtil;

import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueenBeamMeshTest {
	@Test
	void projectAndExportContainTheSameThreeNativeCustomShaderModelEmitters() throws Exception {
		var project = resource("queen_laser_mesh.fxproj");
		var export = resource("queen_laser_mesh.fx");
		PhotonEditorProjectGuardUtil.requireSupportedFile(project.toFile());
		PhotonEditorProjectGuardUtil.requireSupportedFile(export.toFile());
		var projectData = NbtIo.read(project).getCompoundOrEmpty("data");
		var exportedFx = NbtIo.readCompressed(export, NbtAccounter.unlimitedHeap());
		assertEquals(projectData.getCompoundOrEmpty("fx"), exportedFx);
		var layers = exportedFx.getCompoundOrEmpty("fxData").getListOrEmpty("fxObjects").compoundStream().toList();
		assertEquals(3, layers.size());
		String[] expectedModels = {"core", "body", "plasma"};
		float[] expectedScales = {0.52f, 1.0f, 1.42f};
		for (int index = 0; index < layers.size(); index++) {
			var layer = layers.get(index);
			assertEquals("particle_emitter", layer.getStringOr("type", ""));
			var data = layer.getCompoundOrEmpty("data");
			assertEquals(expectedScales[index], data.getCompoundOrEmpty("transform").getListOrEmpty("localScale").getFloatOr(0, 0f), 1e-5f);
			var renderer = data.getCompoundOrEmpty("config").getCompoundOrEmpty("renderer");
			assertEquals("Model", renderer.getStringOr("renderMode", ""));
			var source = renderer.getCompoundOrEmpty("model").getCompoundOrEmpty("source");
			assertEquals("obj_model", source.getStringOr("type", ""));
			assertEquals("lobecorp:models/photon/the_queen_of_hatred/beam/laser_body_" + expectedModels[index] + ".obj",
					source.getCompoundOrEmpty("data").getStringOr("modelLocation", ""));
			var materialEntry = renderer.getCompoundOrEmpty("materials").getListOrEmpty("payload").getCompoundOrEmpty(0);
			var material = materialEntry.getCompoundOrEmpty("material");
			assertEquals("custom_shader", material.getStringOr("type", ""));
			assertEquals("lobecorp:queen_laser_beam",
					material.getCompoundOrEmpty("data").getStringOr("shaderLocation", ""));
		}
	}

	private static Path resource(String file) {
		var relative = Path.of("src/main/resources/assets/lobecorp/fx/the_queen_of_hatred", file);
		for (Path directory = Path.of("").toAbsolutePath(); directory != null; directory = directory.getParent()) {
			var candidate = directory.resolve(relative);
			if (Files.isRegularFile(candidate)) {
				return candidate;
			}
		}
		throw new AssertionError("找不到工程资源：" + relative);
	}

	@Test
	void modesSelectLayerCount() {
		assertEquals(0, QueenBeamMesh.Mode.EMPTY.layers);
		assertEquals(0, QueenBeamMesh.Mode.LEGACY_2D.layers);
		assertEquals(1, QueenBeamMesh.Mode.MESH_SINGLE.layers);
		assertEquals(2, QueenBeamMesh.Mode.MESH_DUAL.layers);
	}

	@Test
	void phaseProgressDrivesOpacity() {
		assertEquals(0.578125f, QueenBeamMesh.opacity(0.25f, false), 1e-6f);
		assertEquals(0.5625f, QueenBeamMesh.opacity(0.25f, true), 1e-6f);
		assertEquals(0f, QueenBeamMesh.opacity(1f, true));
		assertEquals(1f, QueenBeamMesh.opacity(1f, false));
	}
}
