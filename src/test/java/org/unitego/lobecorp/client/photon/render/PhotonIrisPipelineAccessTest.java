package org.unitego.lobecorp.client.photon.render;

import com.lowdragmc.photon.client.render.PhotonPipelines;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class PhotonIrisPipelineAccessTest {
	@Test
	public void restoresPreviousBypassAfterSuccessAndFailure() {
		var value = new AtomicBoolean(false);
		var bridge = new PhotonIrisPipelineAccess.Bypass() {
			@Override
			public boolean bypass() {
				return value.get();
			}

			@Override
			public void bypass(boolean enabled) {
				value.set(enabled);
			}
		};
		PhotonIrisPipelineAccess.withBypass(bridge, () -> assertTrue(value.get()));
		assertFalse(value.get());

		var enabled = new AtomicBoolean(true);
		var enabledBridge = new PhotonIrisPipelineAccess.Bypass() {
			@Override
			public boolean bypass() {
				return enabled.get();
			}

			@Override
			public void bypass(boolean value) {
				enabled.set(value);
			}
		};
		assertThrows(IllegalStateException.class,
				() -> PhotonIrisPipelineAccess.withBypass(enabledBridge, () -> {
					throw new IllegalStateException("draw failed");
				}));
		assertTrue(enabled.get());
	}

	@Test
	public void onlyPhotonOwnedPipelinesBypassIrisOverride() {
		assertTrue(PhotonIrisPipelineAccess.isPhotonPipeline(PhotonPipelines.mask(
				PhotonPipelines.InstancedVariant.TILE, VertexFormat.Mode.QUADS)));
		assertFalse(PhotonIrisPipelineAccess.isPhotonPipeline(RenderPipelines.SOLID_BLOCK));
	}
}
