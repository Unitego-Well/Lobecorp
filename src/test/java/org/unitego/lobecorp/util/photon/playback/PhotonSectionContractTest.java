package org.unitego.lobecorp.util.photon.playback;

import com.lowdragmc.photon.client.fx.timeline.Signal;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.TimelineSection;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class PhotonSectionContractTest {
	@Test
	public void requiresUnmutedContentBeyondTheFinalSectionStart() {
		var timeline = new Timeline();
		timeline.sections().add(new TimelineSection("exit", 8));
		var track = new SignalTrack();
		track.signals().add(new Signal(8, "end"));
		timeline.tracks().add(track);
		assertFalse(PhotonSectionContract.problem(timeline).isEmpty());
		track.signals().add(new Signal(9, "later"));
		track.mute(true);
		assertFalse(PhotonSectionContract.problem(timeline).isEmpty());
		track.mute(false);
		assertEquals("", PhotonSectionContract.problem(timeline));
	}

	@Test
	public void checksGotoAndReleaseReferencesAndRequiredNames() {
		var timeline = new Timeline();
		var enter = new TimelineSection("enter", 0).then(TimelineSection.Then.GOTO).target("missing");
		timeline.sections().add(enter);
		timeline.sections().add(new TimelineSection("exit", 8));
		var track = new SignalTrack();
		track.signals().add(new Signal(9, "end"));
		timeline.tracks().add(track);
		assertFalse(PhotonSectionContract.problem(timeline).isEmpty());
		enter.target("exit");
		timeline.releaseSection("missing");
		assertFalse(PhotonSectionContract.problem(timeline).isEmpty());
		timeline.releaseSection("exit");
		assertEquals("", PhotonSectionContract.problem(timeline, Set.of("enter", "exit"), true));
		assertFalse(PhotonSectionContract.problem(timeline, Set.of("loop"), true).isEmpty());
	}
}
