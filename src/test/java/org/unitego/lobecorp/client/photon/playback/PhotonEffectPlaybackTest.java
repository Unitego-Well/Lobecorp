package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan.Phase;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary.Completion;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary.Definition;
import org.unitego.lobecorp.util.photon.playback.PhotonNamedCodecUtil;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.zip.ZipInputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PhotonEffectPlaybackTest {
	void queenPublishedEffectsCompleteOrReleaseTheirOwnPhases() throws IOException {
		for (var effect : List.of("queen_convergent_collapse", "queen_helix_cataclysm",
				"queen_rampage_charge", "queen_cataclysm_beam")) {
			var path = "/assets/lobecorp/fx/the_queen_of_hatred/" + effect + ".fx";
			try (var input = getClass().getResourceAsStream(path)) {
				assertNotNull(input, path);
				var resource = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
				var controller = resource.getCompoundOrEmpty("fxData").getListOrEmpty("fxObjects").compoundStream()
						.filter(object -> object.getStringOr("type", "").equals("lobecorp_animation_controller"))
						.findFirst().orElseThrow();
				var library = PhotonNamedCodecUtil.read(controller.getCompoundOrEmpty("data").getCompoundOrEmpty("definition"));
				var plan = PhotonEffectPhasePlan.compile(library, library.animations().getFirst());
				assertNotNull(plan, effect);
				var definitions = new EnumMap<Phase, Definition>(Phase.class);
				for (var phase : Phase.values()) {
					var slot = plan.slot(phase);
					assertNotNull(slot, phase.name());
					definitions.put(phase, library.animations().stream().filter(clip -> clip.id().equals(slot.id()))
							.findFirst().orElseThrow());
				}
				var host = new Host(new PhotonBloomContributions(), new Object(), definitions);
				var normal = host.play(plan);
				host.advance(definitions.get(Phase.ENTER).duration());
				assertEquals(Phase.LOOP, normal.phase());
				normal.requestExit();
				assertEquals(Phase.EXIT, normal.phase());
				assertFalse(normal.released());
				var exit = definitions.get(Phase.EXIT);
				if (effect.equals("queen_cataclysm_beam") || effect.equals("queen_rampage_charge")) {
					assertFalse(exit.tracks().isEmpty());
				}
				host.advance(exit.duration() - 1);
				assertFalse(normal.released());
				host.advance(1);
				assertTrue(normal.released());

				host.starts.clear();
				var interrupted = host.play(plan);
				host.advance(1);
				interrupted.requestExit();
				assertEquals(List.of(Phase.ENTER, Phase.EXIT), host.starts);
				interrupted.release();
				assertTrue(interrupted.released());
				assertTrue(host.clips.isEmpty());
				assertTrue(host.playing.isEmpty());
				assertEquals(0, host.bloom.owners(host.target));
			}
		}
	}

	@Test
	void independentBeamKeepsLengthWidthAndEnabledChildBindings() throws IOException {
		try (var pack = new ZipInputStream(getClass().getResourceAsStream("/fxpacks/laser_spell.fxpack"))) {
			var packedEffect = pack.getNextEntry();
			while (packedEffect != null && !packedEffect.getName().endsWith("/laser_spell.fx")) {
				packedEffect = pack.getNextEntry();
			}
			assertNotNull(packedEffect);
			var input = new ByteArrayInputStream(pack.readAllBytes());
			var resource = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
			var controller = resource.getCompoundOrEmpty("fxData").getListOrEmpty("fxObjects").compoundStream()
					.filter(object -> object.getStringOr("type", "").equals("lobecorp_animation_controller"))
					.findFirst().orElseThrow();
			var library = PhotonNamedCodecUtil.read(controller.getCompoundOrEmpty("data").getCompoundOrEmpty("definition"));
			var output = library.animations().stream().filter(clip -> clip.name().equals("laser_start")).findFirst().orElseThrow();
			var child = output.tracks().stream().map(track -> track.getCompoundOrEmpty("data"))
					.filter(track -> track.getStringOr("name", "").equals("laser_playback")).findFirst().orElseThrow();
			var bindings = child.getListOrEmpty("clips").getCompoundOrEmpty(0).getListOrEmpty("inputs");
			var values = Map.of("length", List.of(18F), "width", List.of(0.75F), "enabled", List.of(1F));
			var handle = new PhotonNamedHandle(output, output.duration(), 0, -1, false, false, values);
			for (var entry : values.entrySet()) {
				var parameter = output.parameters().stream().filter(value -> value.name().equals(entry.getKey())).findFirst().orElseThrow();
				assertEquals(entry.getValue(), handle.parameter(parameter.id().toString()));
				assertTrue(bindings.compoundStream().anyMatch(binding -> binding.getBooleanOr("follow", false)
						&& binding.getStringOr("source", "").equals(parameter.id().toString())
						&& binding.getStringOr("target", "").equals(parameter.id().toString())));
			}
		}
	}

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
		private final Map<Phase, Definition> definitions;
		private final PhotonNamedLibrary library;
		private final List<Phase> starts = new ArrayList<>();
		private final List<String> completions = new ArrayList<>();
		private final LinkedHashSet<PhotonEffectPlayback> playing = new LinkedHashSet<>();
		private final LinkedHashSet<PhotonNamedHandle> clips = new LinkedHashSet<>();

		private Host() {
			this(new PhotonBloomContributions(), new Object());
		}

		private Host(PhotonBloomContributions bloom, Object target) {
			this(bloom, target, Map.of(Phase.ENTER, clip("enter", 4), Phase.LOOP, clip("loop", 3), Phase.EXIT, clip("exit", 2)));
		}

		private Host(PhotonBloomContributions bloom, Object target, Map<Phase, Definition> definitions) {
			this.bloom = bloom;
			this.target = target;
			this.definitions = Map.copyOf(definitions);
			library = new PhotonNamedLibrary(new CompoundTag(), "", List.copyOf(definitions.values()), List.of());
		}

		private PhotonEffectPlayback play(boolean enter, boolean loop, boolean exit) {
			var references = new EnumMap<Phase, String>(Phase.class);
			if (enter) references.put(Phase.ENTER, "enter");
			if (loop) references.put(Phase.LOOP, definitions.get(Phase.LOOP).id().toString());
			if (exit) references.put(Phase.EXIT, "exit");
			var plan = PhotonEffectPhasePlan.compile(library, references,
					Map.of(Phase.ENTER, position -> 0.8 * position, Phase.LOOP, _ -> 0.5));
			return play(plan);
		}

		private PhotonEffectPlayback play(PhotonEffectPhasePlan plan) {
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
