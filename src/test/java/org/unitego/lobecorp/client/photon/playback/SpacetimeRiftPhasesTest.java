package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.fx.timeline.SectionClock;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpacetimeRiftPhasesTest {
	@Test
	void runtimeCopyPreservesTheCloseSignal() {
		var definition = new FXData();
		new SpacetimeRiftPhases(100, -1, 11).configure(definition.timeline());

		var playback = definition.copy(false).timeline();
		var track = assertInstanceOf(SignalTrack.class, playback.tracks().getFirst());
		assertNotSame(definition.timeline().tracks().getFirst(), track);
		assertEquals("closed", track.signals().getFirst().name());
		assertEquals(112, track.signals().getFirst().time());
		assertEquals("close", playback.releaseSection());
	}

	@Test
	void warpAnchorReservesMaximumForTransferAndCanCloseFromMidCharge() {
		assertEquals(0, WarpAnchorRiftPlayback.chargingOpenness(-1));
		assertEquals(0.4, WarpAnchorRiftPlayback.chargingOpenness(40));
		assertEquals(0.99, WarpAnchorRiftPlayback.chargingOpenness(100));
		assertEquals(0.99, WarpAnchorRiftPlayback.chargingOpenness(120));
		var phases = new SpacetimeRiftPhases(100, -1, 11);
		phases.jumped(40, 101);
		assertEquals(0.4, phases.openness(101));
		assertEquals(0, phases.openness(112));
		phases.jumped(100, 101);
		assertEquals(1, phases.openness(101));
		assertEquals(0, phases.openness(112));
	}

	@Test
	void timedHoldAndCloseUseTheirOwnDurations() {
		var phases = new SpacetimeRiftPhases(10, 100, 20);
		var clock = start(phases);
		step(clock, 5);
		assertEquals(0.5, phases.openness(clock.time()));
		step(clock, 5);
		assertEquals("hold", clock.current());
		step(clock, 99);
		assertEquals(1, phases.openness(clock.time()));
		step(clock, 1);
		assertEquals("close", clock.current());
		step(clock, 10);
		assertEquals(0.5, phases.openness(clock.time()));
		step(clock, 10);
		assertTrue(clock.endPending());
		assertEquals(0, phases.openness(clock.time()));
	}

	@Test
	void releaseDuringOpeningKeepsTheCurrentAperture() {
		var phases = new SpacetimeRiftPhases(40, -1, 20);
		var clock = start(phases);
		step(clock, 10);
		assertTrue(clock.release());
		assertTrue(clock.applyPendingJump());
		assertEquals(0.25, phases.openness(clock.time()));
		assertFalse(clock.release());
		step(clock, 10);
		assertEquals(0.125, phases.openness(clock.time()));
	}

	@Test
	void indefiniteHoldCanBeReleasedAfterManyLoops() {
		var phases = new SpacetimeRiftPhases(0, -1, 0);
		var clock = start(phases);
		step(clock, 300);
		assertEquals("hold", clock.current());
		assertEquals(1, phases.openness(clock.time()));
		assertTrue(clock.release());
		clock.applyPendingJump();
		assertEquals(0, phases.openness(clock.time()));
	}

	@Test
	void zeroHoldGoesStraightFromOpenToClose() {
		var phases = new SpacetimeRiftPhases(2, 0, 2);
		var clock = start(phases);
		step(clock, 2);
		assertEquals("close", clock.current());
		assertEquals(1, phases.openness(clock.time()));
		step(clock, 2);
		assertEquals(0, phases.openness(clock.time()));
	}

	private static SectionClock start(SpacetimeRiftPhases phases) {
		var timeline = new Timeline();
		phases.configure(timeline);
		var clock = new SectionClock(timeline.sections(), timeline.getDuration(), timeline.releaseSection(), timeline.releaseNow());
		clock.jumpListener(phases::jumped);
		clock.begin(null);
		return clock;
	}

	private static void step(SectionClock clock, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			clock.step(1);
		}
	}
}
