package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.TimelinePlayer;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.playback.section.SectionedEffectHandle;
import org.unitego.lobecorp.client.photon.playback.section.SectionedEffectManager;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class PhotonGeoEffectTest {
	@Test
	public void closeAfterForceStopDestroysTheRuntimeOnce() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		when(runtime.isTracked()).thenReturn(true);
		when(runtime.isValid()).thenReturn(true);
		effect.stop(true);
		effect.stop(true);
		effect.close();
		effect.close();
		assertFalse(effect.restart());
		verify(runtime).emit(effect);
		verify(runtime).destroy(true);
	}

	@Test
	public void restartedRuntimeOwnsANewStopAndSoftStopStillAllowsForcedClose() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		when(runtime.isTracked()).thenReturn(true);
		when(runtime.isValid()).thenReturn(true);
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
	}

	@Test
	public void finishedEffectCannotBeRearmed() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		when(runtime.isFinished()).thenReturn(true);
		effect.stop(true);
		assertFalse(effect.restart());
		verify(runtime, never()).destroy(true);
	}

	@Test
	public void softStopTracksReleaseAndDrainDespiteInvalidity() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		when(runtime.isTracked()).thenReturn(true);
		effect.start();
		effect.stop(false);
		effect.stop(false);
		when(runtime.isReleasing()).thenReturn(true);
		assertEquals(PhotonGeoEffect.State.EXITING, effect.state());
		assertFalse(effect.canAcceptCommands());
		assertFalse(effect.restart());
		when(runtime.isReleasing()).thenReturn(false);
		assertEquals(PhotonGeoEffect.State.DRAINING, effect.state());
		when(runtime.isFinished()).thenReturn(true);
		assertFalse(effect.isTrackingTail());
		verify(runtime).destroy(false);
		verify(runtime, never()).destroy(true);
	}

	private static PhotonGeoEffect effect(FXRuntime runtime) {
		var definition = mock(FX.class);
		when(definition.createRuntime(true)).thenReturn(runtime);
		var sections = new TimelinePlayer(runtime, new Timeline()).sections();
		when(runtime.sections()).thenReturn(sections);
		var level = mock(Level.class);
		return new PhotonGeoEffect(definition, level, () -> level);
	}

	@Test
	public void expiredLeaseRejectsCommandsAndRestart() {
		var runtime = mock(FXRuntime.class);
		var effect = effect(runtime);
		effect.start();
		PhotonRuntimeFactory.invalidateWorld();
		assertEquals(PhotonGeoEffect.State.CLOSED, effect.state());
		assertFalse(effect.restart());
		effect.stop(false);
		verify(runtime, never()).destroy(false);
		effect.close();
	}

	@Test
	public void replacementLeavesOldTailTrackedAndRejectsOldExitCommand() {
		var oldRuntime = mock(FXRuntime.class);
		var nextRuntime = mock(FXRuntime.class);
		var oldEffect = effect(oldRuntime);
		var nextEffect = effect(nextRuntime);
		when(oldRuntime.isTracked()).thenReturn(true);
		when(nextRuntime.isTracked()).thenReturn(true);
		when(oldRuntime.isValid()).thenReturn(true);
		when(nextRuntime.isValid()).thenReturn(true);
		oldEffect.start();
		nextEffect.start();
		var oldHandle = new SectionedEffectHandle(oldEffect);
		var nextHandle = new SectionedEffectHandle(nextEffect);
		var manager = new SectionedEffectManager<String>();
		assertTrue(manager.bind("cast", oldHandle));
		assertTrue(manager.bind("cast", nextHandle));
		assertFalse(manager.requestExit("cast", oldHandle));
		manager.tick();
		assertEquals(nextHandle, manager.commandTarget("cast"));
		verify(oldRuntime).destroy(false);
		verify(oldRuntime, never()).destroy(true);
		when(oldRuntime.isFinished()).thenReturn(true);
		manager.tick();
		verify(oldRuntime).destroy(true);
		verify(nextRuntime, never()).destroy(true);
		manager.forceCloseAll();
		verify(nextRuntime).destroy(true);
	}
}
