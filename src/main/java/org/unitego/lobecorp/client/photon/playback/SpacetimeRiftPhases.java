package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.timeline.Signal;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.TimelineSection;
import com.lowdragmc.photon.gui.editor.view.timeline.PhotonTrackTypes;

/// 单个裂缝实例的分段和开度。手动释放时只改变闭合起点。
final class SpacetimeRiftPhases {
	private static final String RELEASE = "close";
	private final int openTicks;
	private final int holdTicks;
	private final int closeTicks;
	private final double releaseStart;
	private double closeFrom = 1;

	SpacetimeRiftPhases(int openTicks, int holdTicks, int closeTicks) {
		this.openTicks = openTicks;
		this.holdTicks = holdTicks;
		this.closeTicks = closeTicks;
		releaseStart = (double) openTicks + (holdTicks == -1 ? 1 : holdTicks);
	}

	void configure(Timeline timeline) {
		if (openTicks > 0) {
			timeline.sections().add(new TimelineSection("open", 0));
		}
		if (holdTicks != 0) {
			timeline.sections().add(new TimelineSection("hold", openTicks)
					.repeat(holdTicks == -1 ? TimelineSection.FOREVER : 1));
		}
		timeline.sections().add(new TimelineSection(RELEASE, releaseStart).then(TimelineSection.Then.END));
		timeline.releaseSection(RELEASE).releaseNow(true);
		// 原生时钟以末尾信号为内容终点；零刻闭合也需要一个可跳转的释放段。
		var end = (SignalTrack) PhotonTrackTypes.SIGNAL.create();
		end.signals().add(new Signal(releaseStart + Math.max(1, closeTicks), "closed"));
		timeline.tracks().add(end);
	}

	void jumped(double from, double to) {
		if (to == releaseStart) {
			closeFrom = openness(from);
		}
	}

	double openness(double time) {
		if (time >= releaseStart) {
			return closeTicks == 0 ? 0 : closeFrom * Math.clamp(1 - (time - releaseStart) / closeTicks, 0, 1);
		}
		return openTicks == 0 ? 1 : Math.clamp(time / openTicks, 0, 1);
	}
}
