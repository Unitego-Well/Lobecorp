package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.timeline.SectionClock;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.gameobject.emitter.data.EmissionSetting.Burst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorProjectGuardUtil;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload;
import org.unitego.lobecorp.util.photon.playback.PhotonSectionContract;

import java.util.List;
import java.util.UUID;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SpacetimeRiftPhasesTest {
	@Test
	void guardPreservesUnknownFieldsInExportFile(@TempDir Path directory) throws Exception {
		var timeline = new Timeline();
		new SpacetimeRiftPhases(27, 53, 11).configure(timeline);
		var provider = HolderLookup.Provider.create(Stream.empty());
		var serialized = timeline.serializeNBT(provider);
		serialized.putString("futureHint", "preserve");
		var data = new CompoundTag();
		data.put("fxObjects", new ListTag());
		data.put("timeline", serialized);
		var root = new CompoundTag();
		root.put("fxData", data);
		var file = directory.resolve("probe.fx");
		NbtIo.writeCompressed(root, file);
		PhotonEditorProjectGuardUtil.requireSupportedFile(file.toFile());
		assertEquals(root, NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
	}
	@Test
	void rejectsAuthoredCloseBeforeHold() {
		var timeline = new Timeline();
		new SpacetimeRiftPhases(27, 53, 11).configure(timeline);
		timeline.sections().getLast().start(20);
		assertThrows(IllegalArgumentException.class, () -> SpacetimeRiftPhases.authored(timeline));
	}

	@Test
	void zeroCloseHidesImmediatelyBeforeSentinelFinishes() {
		var phases = new SpacetimeRiftPhases(2, 1, 0);
		var timeline = new Timeline();
		phases.configure(timeline);
		assertEquals(0, phases.openness(3));
		assertEquals(4, timeline.getDuration());
	}
	@Test
	void preparedAndColdRuntimesHaveIndependentTimelines() {
		var source = new FX();
		new SpacetimeRiftPhases(27, 53, 11).configure(source.getFxData().timeline());
		SpacetimeRiftEffect.prepare(source);
		var first = SpacetimeRiftEffect.acquire(source).createRuntime().fxData.timeline();
		var cold = SpacetimeRiftEffect.acquire(source).createRuntime().fxData.timeline();
		assertEquals(first.getDuration(), cold.getDuration());
		assertEquals(first.releaseSection(), cold.releaseSection());
		first.sections().getFirst().name("changed");
		first.tracks().clear();
		assertEquals("open", cold.sections().getFirst().name());
		assertEquals("open", source.getFxData().timeline().sections().getFirst().name());
		assertFalse(cold.tracks().isEmpty());
	}

	@Test
	void rejectsPriorChargeSettlementEvenAtTheSameTick() {
		var event = new WarpAnchorRiftPayload(Level.OVERWORLD, UUID.randomUUID(), Vec3.ZERO,
				WarpAnchorRiftPayload.Phase.CANCEL, 80, 12);
		assertTrue(WarpAnchorRiftPlayback.matchesGeneration(12, event));
		assertFalse(WarpAnchorRiftPlayback.matchesGeneration(13, event));
	}
	@Test
	void assetsRoundTripAndDefineDefaultTiming() throws Exception {
		var directory = Path.of("src/main/resources/assets/lobecorp/fx/prototypes");
		for (var root = Path.of("").toAbsolutePath(); root != null; root = root.getParent()) {
			if (Files.isDirectory(root.resolve(directory))) {
				directory = root.resolve(directory);
				break;
			}
		}
		var project = NbtIo.read(directory.resolve("spacetime_rift.fxproj")).getCompoundOrEmpty("data").getCompoundOrEmpty("fx");
		var export = NbtIo.readCompressed(directory.resolve("spacetime_rift.fx"), NbtAccounter.unlimitedHeap());
		var authored = project.getCompoundOrEmpty("fxData").getCompoundOrEmpty("timeline");
		assertEquals(authored, export.getCompoundOrEmpty("fxData").getCompoundOrEmpty("timeline"));
		var provider = HolderLookup.Provider.create(Stream.empty());
		var timeline = new Timeline();
		timeline.deserializeNBT(provider, authored);
		assertEquals("", PhotonSectionContract.problem(timeline));
		assertEquals(authored, timeline.serializeNBT(provider));
		var copy = timeline.copy();
		var hold = copy.sections().get(1);
		hold.start(hold.start() + 4);
		assertEquals(4, SpacetimeRiftPhases.authored(copy).openingTicks() - SpacetimeRiftPhases.authored(timeline).openingTicks());
		assertTrue(new SpacetimeRiftPayload(Level.OVERWORLD, BlockPos.ZERO, -1, -1, -1).usesAssetTiming());
		assertFalse(new SpacetimeRiftPayload(Level.OVERWORLD, BlockPos.ZERO, 0, -1, 0).usesAssetTiming());
	}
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
	void retimingOneRiftKeepsTheAuthoredAndConcurrentBurstSchedulesIndependent() {
		var opening = new Burst();
		opening.time = 9;
		opening.interval = 3;
		opening.cycles = 2;
		opening.probability = 0.75f;
		var sustained = new Burst();
		sustained.time = 18;
		sustained.interval = 5;
		sustained.cycles = 4;
		var authored = List.of(opening, sustained);

		var slow = new SpacetimeRiftPhases(81, -1, 11).timeBursts(authored);
		var instant = new SpacetimeRiftPhases(0, 20, 11).timeBursts(authored);
		assertEquals(27, slow.getFirst().time);
		assertEquals(9, slow.getFirst().interval);
		assertEquals(2, slow.getFirst().cycles);
		assertEquals(0.75f, slow.getFirst().probability);
		assertEquals(54, slow.getLast().time);
		assertEquals(5, slow.getLast().interval);
		assertEquals(0, slow.getLast().cycles);
		assertEquals(0, instant.getFirst().time);
		assertEquals(1, instant.getFirst().interval);
		assertEquals(9, opening.time);
		assertEquals(3, opening.interval);
		assertEquals(4, sustained.cycles);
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
	void manualReleaseSkipsTheRemainingFiniteHold() {
		var phases = new SpacetimeRiftPhases(10, 100, 20);
		var clock = start(phases);
		step(clock, 15);
		assertEquals("hold", clock.current());
		assertTrue(clock.release());
		assertTrue(clock.applyPendingJump());
		assertEquals("close", clock.current());
		assertEquals(1, phases.openness(clock.time()));
		step(clock, 20);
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
