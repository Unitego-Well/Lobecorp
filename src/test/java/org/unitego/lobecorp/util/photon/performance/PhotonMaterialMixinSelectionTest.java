package org.unitego.lobecorp.util.photon.performance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.launch.plugin.PhotonMixinPlugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// 不加载客户端类；检查材质探针显式开关与生产元数据入口隔离。
public class PhotonMaterialMixinSelectionTest {
	private static final String PROPERTY = "lobecorp.photon.diag.material";
	private static final List<String> MIXINS = List.of("MaterialSettingMixin", "MaterialRenderTypesMixin",
			"ShaderGraphMaterialMixin", "KilaMaterialMixin", "KilaPipelinesMixin", "ShaderGraphRuntimeMixin", "RenderTypeFactoryMixin",
			"PhotonPipelinesMixin", "GlDeviceMixin", "GlProgramMixin");

	@Test
	public void materialHooksRequireExplicitFlagAndRestorePriorProperty() {
		var prior = System.getProperty(PROPERTY);
		try {
			var plugin = new PhotonMixinPlugin();
			System.clearProperty(PROPERTY);
			for (var mixin : MIXINS) {
				assertFalse(plugin.shouldApplyMixin("unused", fullName(mixin)), mixin);
			}

			System.setProperty(PROPERTY, "true");
			for (var mixin : MIXINS) {
				assertTrue(plugin.shouldApplyMixin("unused", fullName(mixin)), mixin);
			}

			System.setProperty(PROPERTY, "false");
			for (var mixin : MIXINS) {
				assertFalse(plugin.shouldApplyMixin("unused", fullName(mixin)), mixin);
			}
		} finally {
			if (prior == null) {
				System.clearProperty(PROPERTY);
			} else {
				System.setProperty(PROPERTY, prior);
			}
		}
	}

	@Test
	public void productionMetadataRemainsInstalledWithoutMaterialDiagnostics() {
		var plugin = new PhotonMixinPlugin();
		assertTrue(plugin.shouldApplyMixin("unused",
				"org.unitego.lobecorp.mixin.photon.performance.client.PhotonPersistedMetadataMixin"));
	}

	@Test
	public void allMaterialHooksAreRegisteredInClientManifest() throws IOException {
		for (var mixin : MIXINS) {
			var config = switch (mixin) {
				case "RenderTypeFactoryMixin" -> "lobecorp.kilagraph.mixins.json";
				case "GlDeviceMixin", "GlProgramMixin" -> "lobecorp.mixins.json";
				default -> "lobecorp.photon.mixins.json";
			};
			assertClientMixin(config, mixin);
		}
	}

	private static void assertClientMixin(String config, String mixin) throws IOException {
		try (var input = PhotonMaterialMixinSelectionTest.class.getResourceAsStream("/META-INF/" + config)) {
			if (input == null) {
				throw new IOException("缺少生产 Mixin 清单：" + config);
			}

			var manifest = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
			var name = "photon.performance.client." + mixin;
			assertTrue(hasMixin(manifest, "client", name), config + " client: " + name);
			assertFalse(hasMixin(manifest, "mixins", name), config + " mixins: " + name);
			assertFalse(hasMixin(manifest, "server", name), config + " server: " + name);
		}
	}

	private static boolean hasMixin(JsonObject manifest, String section, String name) {
		var mixins = manifest.getAsJsonArray(section);
		return mixins != null && mixins.asList().stream().anyMatch(entry -> name.equals(entry.getAsString()));
	}

	private static String fullName(String mixin) {
		return "org.unitego.lobecorp.mixin.photon.performance.client." + mixin;
	}
}
