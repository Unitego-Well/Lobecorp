package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.timeline.Signal;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.TimelineSection;
import com.lowdragmc.photon.client.gameobject.emitter.data.EmissionSetting.Burst;
import com.lowdragmc.photon.gui.editor.view.timeline.PhotonTrackTypes;

import java.util.ArrayList;
import java.util.List;

/// 单个裂缝实例的分段和开度。手动释放时只改变闭合起点。
public class SpacetimeRiftPhases {
	private static final String RELEASE = "close";
	private final int openTicks;
	private final int holdTicks;
	private final int closeTicks;
	private final double releaseStart;
	private double closeFrom = 1;

	public SpacetimeRiftPhases(int openTicks, int holdTicks, int closeTicks) {
		this.openTicks = openTicks;
		this.holdTicks = holdTicks;
		this.closeTicks = closeTicks;
		releaseStart = (double) openTicks + (holdTicks == -1 ? 1 : holdTicks);
	}

	public void configure(Timeline timeline) {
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

	/// 资源中的裂岸喷发按 27 刻展开编排。最后一组维持原间隔，直至裂缝收尾。
	public List<Burst> timeBursts(List<Burst> authored) {
		double factor = openTicks / 27.0;
		var timed = new ArrayList<Burst>(authored.size());
		for (int index = 0; index < authored.size(); index++) {
			var source = authored.get(index);
			boolean sustain = index == authored.size() - 1;
			var burst = new Burst();
			burst.setCount(source.getCount());
			burst.probability = source.probability;
			burst.time = (int) Math.min(Integer.MAX_VALUE, Math.round(source.time * factor));
			burst.interval = sustain ? source.interval : Math.clamp(Math.round(source.interval * factor), 1, Integer.MAX_VALUE);
			burst.cycles = sustain ? 0 : source.cycles;
			timed.add(burst);
		}
		return timed;
	}

	public void jumped(double from, double to) {
		if (to == releaseStart) {
			closeFrom = openness(from);
		}
	}

	public double openness(double time) {
		if (time >= releaseStart) {
			return closeTicks == 0 ? 0 : closeFrom * Math.clamp(1 - (time - releaseStart) / closeTicks, 0, 1);
		}
		return openTicks == 0 ? 1 : Math.clamp(time / openTicks, 0, 1);
	}
}
