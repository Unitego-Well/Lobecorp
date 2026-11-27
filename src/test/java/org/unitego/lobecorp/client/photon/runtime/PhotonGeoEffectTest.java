package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXRuntime;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class PhotonGeoEffectTest {
	@Test
	public void closeAfterForceStopDestroysTheRuntimeOnce() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		effect.stop(true);
		effect.stop(true);
		effect.close();
		effect.close();
		assertFalse(effect.restart());
		verify(runtime).emit(effect);
		verify(runtime).destroy(true);
		verifyNoMoreInteractions(runtime);
	}

	@Test
	public void restartedRuntimeOwnsANewStopAndSoftStopStillAllowsForcedClose() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		effect.stop(true);
		assertTrue(effect.restart());
		effect.stop(false);
		effect.close();
		var order = inOrder(runtime);
		order.verify(runtime).emit(effect);
		order.verify(runtime).destroy(true);
		order.verify(runtime).emit(effect);
		order.verify(runtime).destroy(false);
		order.verify(runtime).destroy(true);
		verifyNoMoreInteractions(runtime);
	}

	private static PhotonGeoEffect effect(FXRuntime runtime) {
		var definition = mock(FX.class);
		when(definition.createRuntime(true)).thenReturn(runtime);
		return new PhotonGeoEffect(definition, mock(Level.class));
	}
}
