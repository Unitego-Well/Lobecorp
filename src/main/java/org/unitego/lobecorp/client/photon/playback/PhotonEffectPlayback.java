package org.unitego.lobecorp.client.photon.playback;

import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan.Phase;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/// 一个业务句柄拥有阶段游标及其全部贡献，切段时保留业务形参。
public final class PhotonEffectPlayback {
	private final PhotonEffectPhasePlan plan;
	private final Driver driver;
	private final PhotonBloomContributions bloom;
	private final Object target;
	private final Map<String, List<Float>> parameters = new LinkedHashMap<>();
	private @Nullable Phase phase;
	private @Nullable PhotonNamedHandle clip;
	private double exitBase;
	private double sampledBloom;
	private boolean released;
	private boolean hostClosed;

	PhotonEffectPlayback(PhotonEffectPhasePlan plan, Driver driver, PhotonBloomContributions bloom,
	                     Object target, Map<String, List<Float>> inputs) {
		this.plan = plan;
		this.driver = driver;
		this.bloom = bloom;
		this.target = target;
		inputs.forEach((key, value) -> parameters.put(key, List.copyOf(value)));
	}

	void start() {
		switchTo(plan.slot(Phase.ENTER) == null ? Phase.LOOP : Phase.ENTER);
	}

	public @Nullable Phase phase() {
		return phase;
	}

	public double phaseTime() {
		return clip == null ? 0 : clip.progress(0) * clip.clock().duration();
	}

	public boolean released() {
		return released;
	}

	void hostClosed() {
		hostClosed = true;
		finish();
	}

	public void parameters(Map<String, List<Float>> inputs) {
		if (released || clip == null) {
			return;
		}
		inputs.forEach((key, value) -> parameters.put(key, List.copyOf(value)));
		clip.parameters(parameters);
		driver.refresh();
	}

	/// 仅计算指定阶段的泛光，局部时间使用命名片段的制作刻。
	public double sampleBloom(Phase requested, double authoredTime) {
		return plan.sampleBloom(requested, authoredTime, driver.authoredDuration(requested), parameters, exitBase);
	}

	public void requestExit() {
		if (released || phase == Phase.EXIT) {
			return;
		}
		exitBase = sampledBloom;
		switchTo(Phase.EXIT);
		driver.refresh();
	}

	public void release() {
		if (!released && !hostClosed) {
			finish();
			driver.refresh();
		}
	}

	void finish() {
		if (released) {
			return;
		}
		released = true;
		phase = null;
		bloom.release(target, this);
		stopClip();
		driver.unregister(this);
	}

	void advance(double ticks) {
		while (!released && clip != null) {
			var current = clip;
			var clock = current.clock();
			double remaining = (1 - clock.progress(0)) * clock.duration();
			boolean complete = phase != Phase.LOOP && ticks >= remaining;
			current.advance(complete ? remaining : ticks);
			if (complete) {
				clock.complete();
			}
			driver.progress(current);
			if (!complete || clip != current) {
				return;
			}
			driver.complete(current);
			ticks -= remaining;
			if (phase == Phase.EXIT) {
				hostClosed();
			} else if (plan.slot(Phase.LOOP) != null) {
				switchTo(Phase.LOOP);
			} else {
				requestExit();
			}
		}
	}

	void sample(double partial) {
		if (phase != null && clip != null) {
			var slot = plan.slot(phase);
			if (slot != null) {
				sampledBloom = slot.bloom(clip.progress(partial), phase, exitBase, parameters);
				bloom.put(target, this, sampledBloom);
			}
		}
	}

	private void switchTo(Phase next) {
		if (plan.slot(next) == null) {
			finish();
			return;
		}
		stopClip();
		phase = next;
		clip = driver.start(this, next, parameters);
		sample(0);
	}

	private void stopClip() {
		var previous = clip;
		clip = null;
		if (previous != null) {
			driver.stop(previous);
		}
	}

	interface Driver {
		PhotonNamedHandle start(PhotonEffectPlayback owner, Phase phase, Map<String, List<Float>> inputs);

		double authoredDuration(Phase phase);

		void progress(PhotonNamedHandle handle);

		void complete(PhotonNamedHandle handle);

		void stop(PhotonNamedHandle handle);

		void unregister(PhotonEffectPlayback playback);

		void refresh();
	}
}
