package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.playback.timeline.PhotonParticleStormTrack;
import org.unitego.lobecorp.client.photon.playback.timeline.PhotonParticleStormTrack.Action;
import org.unitego.lobecorp.client.photon.playback.timeline.PhotonParticleStormTrack.Cue;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhotonParticleStormTrackTest {

	@Test
	void initialLateSeekRestoresOnlyCurrentIntervalAndCloseReleasesIt() {
		var backend = new Counter();
		var preset = Identifier.parse("snowstorm:loading");
		try (var track = new PhotonParticleStormTrack(List.of(
				new Cue(UUID.randomUUID(), Action.INSTANT, 0, 0, preset, null),
				new Cue(UUID.randomUUID(), Action.INTERVAL, 0, 1, preset, null),
				new Cue(UUID.randomUUID(), Action.INTERVAL, 1, 5, preset, null)), backend)) {
			track.seek(3, 2);
			track.forward(3, 2);
			assertEquals(1, backend.starts);
			assertEquals(0, backend.stops);
		}
		assertEquals(1, backend.releases);
	}

	@Test
	void forwardAndSeekAreDifferent() {
		var backend = new Counter();
		var preset = Identifier.parse("particlestorm:loading");
		var interval = UUID.randomUUID();
		var track = new PhotonParticleStormTrack(List.of(new Cue(UUID.randomUUID(), Action.INSTANT, 0, 0, preset, null),
				new Cue(interval, Action.INTERVAL, 1, 5, preset, null),
				new Cue(UUID.randomUUID(), Action.STOP, 3, 3, null, interval)), backend);
		track.forward(0, 0);
		track.forward(0, 0);
		assertEquals(1, backend.starts);
		track.seek(0, 2);
		track.seek(0, 2);
		assertEquals(2, backend.starts);
		track.forward(0, 3);
		assertEquals(1, backend.stops);
		track.seek(0, 0);
		assertEquals(2, backend.starts);
		track.forward(1, 0);
		assertEquals(3, backend.starts);
		track.close();
		assertEquals(3, backend.releases);
	}

	@Test
	void targetingCannotStopAnotherOwner() {
		var backend = new Counter();
		var interval = UUID.randomUUID();
		var cues = List.of(new Cue(interval, Action.INTERVAL, 1, 5, Identifier.parse("particlestorm:loading"), null));
		try (var first = new PhotonParticleStormTrack(cues, backend); var second = new PhotonParticleStormTrack(cues, backend)) {
			first.seek(0, 1);
			second.seek(0, 1);
			first.forward(0, 5);
			second.seek(0, 2);
			assertEquals(2, backend.starts);
			assertEquals(1, backend.stops);
		}
		assertEquals(2, backend.releases);
	}

	private static final class Counter implements PhotonParticleStormTrack.Backend {
		private int starts;
		private int stops;
		private int releases;

		@Override
		public PhotonParticleStormTrack.Emitter start(Identifier preset) {
			starts++;
			return new PhotonParticleStormTrack.Emitter() {
				@Override public void stop() { stops++; }
				@Override public void release() { releases++; }
			};
		}
	}
}
