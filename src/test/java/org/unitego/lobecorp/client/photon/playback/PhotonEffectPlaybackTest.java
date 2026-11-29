package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan.Phase;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary.Completion;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary.Definition;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PhotonEffectPlaybackTest {
	@Test
	void transfersRemainingTicksAndCompletesExitOnce() {
		var host = new Host();
		var playback = host.play(true, true, true);
		host.advance(5);
		assertEquals(Phase.LOOP, playback.phase());
		assertEquals(1, playback.phaseTime(), 1e-9);
		playback.requestExit();
		host.advance(2);
		assertEquals(List.of(Phase.ENTER, Phase.LOOP, Phase.EXIT), host.starts);
		assertEquals(List.of("enter", "exit"), host.completions);
		assertTrue(playback.released());
		assertEquals(0, host.bloom.owners(host.target));
	}

	@Test
	void interruptingEnterKeepsItsOwnLastSampleAndNeverStartsLoop() {
		var host = new Host();
		var playback = host.play(true, true, true);
		host.advance(2);
		var otherOwner = new Object();
		host.bloom.put(host.target, otherOwner, 0.2);
		playback.requestExit();
		playback.requestExit();
		assertEquals(List.of(Phase.ENTER, Phase.EXIT), host.starts);
		assertEquals(0.4, playback.sampleBloom(Phase.EXIT, 0), 1e-9);
		assertEquals(0.7, host.bloom.intensity(host.target, 0.1f), 1e-6);
		host.advance(1);
		assertEquals(0.5, host.bloom.intensity(host.target, 0.1f), 1e-6);
	}

	@Test
	void closingEachPhaseClearsOwnedStateAndLeavesOtherHost() {
		for (var phase : Phase.values()) {
			var host = new Host();
			var other = new Host(host.bloom, host.target);
			other.play(false, true, true);
			var playback = host.play(true, true, true);
			if (phase == Phase.LOOP) {
				host.advance(4);
			} else if (phase == Phase.EXIT) {
				playback.requestExit();
			}
			assertEquals(phase, playback.phase());
			host.close();
			assertTrue(host.playing.isEmpty());
			assertTrue(host.clips.isEmpty());
			assertEquals(1, host.bloom.owners(host.target));
			playback.release();
			playback.requestExit();
			playback.advance(10);
			playback.sample(1);
			assertEquals(1, host.bloom.owners(host.target));
			assertEquals(0.6, host.bloom.intensity(host.target, 0.1f), 1e-6);
			other.close();
		}
	}

	@Test
	void repeatedFrameSamplesDoNotAdvanceAndMissingExitReleases() {
		var host = new Host();
		var playback = host.play(false, true, false);
		playback.sample(0.5);
		playback.sample(0.5);
		assertEquals(0, playback.phaseTime());
		assertEquals(1, host.bloom.owners(host.target));
		playback.requestExit();
		assertTrue(playback.released());
		assertEquals(0, host.bloom.owners(host.target));
		var oneShot = host.play(true, false, false);
		host.advance(4);
		assertTrue(oneShot.released());
	}

	@Test
	void invalidReferenceIdentifiesSlotAndNeverCreatesAHandle() {
		var host = new Host();
		var failure = assertThrows(IllegalArgumentException.class, () -> PhotonEffectPhasePlan.compile(host.library,
				Map.of(Phase.ENTER, "enter", Phase.EXIT, "missing"), Map.of()));
		assertTrue(failure.getMessage().contains("EXIT"));
		assertTrue(failure.getMessage().contains("missing"));
		assertTrue(host.clips.isEmpty());
	}

	private static Definition clip(String name, double duration) {
		return new Definition(new CompoundTag(), UUID.randomUUID(), name, duration, false, false, true, 0,
				Completion.HOLD, "", List.of(), List.of(), List.of(), List.of());
	}

	private static final class Host implements PhotonEffectPlayback.Driver {
		private final PhotonBloomContributions bloom;
		private final Object target;
		private final Map<Phase, Definition> definitions = Map.of(Phase.ENTER, clip("enter", 4),
				Phase.LOOP, clip("loop", 3), Phase.EXIT, clip("exit", 2));
		private final PhotonNamedLibrary library = new PhotonNamedLibrary(new CompoundTag(), "", List.copyOf(definitions.values()), List.of());
		private final List<Phase> starts = new ArrayList<>();
		private final List<String> completions = new ArrayList<>();
		private final LinkedHashSet<PhotonEffectPlayback> playing = new LinkedHashSet<>();
		private final LinkedHashSet<PhotonNamedHandle> clips = new LinkedHashSet<>();

		private Host() {
			this(new PhotonBloomContributions(), new Object());
		}

		private Host(PhotonBloomContributions bloom, Object target) {
			this.bloom = bloom;
			this.target = target;
		}

		private PhotonEffectPlayback play(boolean enter, boolean loop, boolean exit) {
			var references = new EnumMap<Phase, String>(Phase.class);
			if (enter) references.put(Phase.ENTER, "enter");
			if (loop) references.put(Phase.LOOP, definitions.get(Phase.LOOP).id().toString());
			if (exit) references.put(Phase.EXIT, "exit");
			var plan = PhotonEffectPhasePlan.compile(library, references,
					Map.of(Phase.ENTER, position -> 0.8 * position, Phase.LOOP, _ -> 0.5));
			var playback = new PhotonEffectPlayback(plan, this, bloom, target, Map.of());
			playing.add(playback);
			playback.start();
			return playback;
		}

		private void advance(double ticks) {
			List.copyOf(playing).forEach(playback -> playback.advance(ticks));
			refresh();
		}

		@Override
		public PhotonNamedHandle start(PhotonEffectPlayback owner, Phase phase, Map<String, List<Float>> inputs) {
			var definition = definitions.get(phase);
			var clip = new PhotonNamedHandle(definition, definition.duration(), 0, -1, phase == Phase.LOOP, false, inputs);
			clips.add(clip);
			starts.add(phase);
			return clip;
		}

		@Override
		public double authoredDuration(Phase phase) {
			return definitions.get(phase).duration();
		}

		@Override
		public void progress(PhotonNamedHandle handle) {
		}

		@Override
		public void complete(PhotonNamedHandle handle) {
			completions.add(handle.definition().name());
		}

		@Override
		public void stop(PhotonNamedHandle handle) {
			clips.remove(handle);
			handle.dispose();
		}

		@Override
		public void unregister(PhotonEffectPlayback playback) {
			playing.remove(playback);
		}

		@Override
		public void refresh() {
			playing.forEach(playback -> playback.sample(0));
		}

		public void close() {
			List.copyOf(playing).forEach(PhotonEffectPlayback::finish);
		}
	}
}
