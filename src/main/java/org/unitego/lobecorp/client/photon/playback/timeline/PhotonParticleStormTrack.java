package org.unitego.lobecorp.client.photon.playback.timeline;

import net.minecraft.resources.Identifier;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// 单个播放所有者的发射轨游标。定位不回放瞬发，停止只影响对应片段。
public final class PhotonParticleStormTrack implements AutoCloseable {

	private final List<Cue> cues;
	private final Backend backend;
	private final Map<UUID, Emitter> active = new HashMap<>();
	private final List<Emitter> owned = new ArrayList<>();
	private long cycle = -1;
	private double time = -1;

	public PhotonParticleStormTrack(List<Cue> cues, Backend backend) {
		this.cues = cues.stream().sorted(Comparator.comparingDouble(cue -> cue.start)).toList();
		this.backend = backend;
	}

	public void forward(long nextCycle, double nextTime) {
		if (nextCycle < cycle || nextCycle == cycle && nextTime < time) {
			seek(nextCycle, nextTime);
			return;
		}
		owned.removeIf(Emitter::finished);
		if (nextCycle != cycle) {
			if (cycle >= 0) {
				cross(time, Double.POSITIVE_INFINITY);
				for (long round = cycle + 1; round < nextCycle; round++) {
					cross(-1, Double.POSITIVE_INFINITY);
				}
			}
			active.keySet().removeIf(id -> stop(active.get(id)));
			time = -1;
		}
		cross(time, nextTime);
		seek(nextCycle, nextTime);
	}

	public void seek(long nextCycle, double nextTime) {
		var desired = new HashSet<UUID>();
		for (var cue : cues) {
			if (cue.start > nextTime) {
				break;
			}
			if (cue.action == Action.INTERVAL && nextTime < cue.end) {
				desired.add(cue.id);
			} else if (cue.action == Action.STOP) {
				desired.remove(cue.target);
			}
		}
		active.entrySet().removeIf(entry -> !desired.contains(entry.getKey()) && stop(entry.getValue()));
		for (var cue : cues) {
			if (desired.contains(cue.id)) {
				active.computeIfAbsent(cue.id, _ -> start(cue));
			}
		}
		cycle = nextCycle;
		time = nextTime;
	}

	private void cross(double from, double to) {
		for (var cue : cues) {
			if (cue.action == Action.INSTANT && from < cue.start && cue.start <= to) {
				start(cue);
			}
		}
	}

	private Emitter start(Cue cue) {
		var emitter = backend.start(cue.preset);
		owned.add(emitter);
		return emitter;
	}

	private static boolean stop(Emitter emitter) {
		emitter.stop();
		return true;
	}

	@Override
	public void close() {
		owned.forEach(Emitter::release);
		owned.clear();
		active.clear();
	}

	public enum Action {
		INSTANT, INTERVAL, STOP
	}

	public static final class Cue {
		private final UUID id;
		private final Action action;
		private final double start;
		private final double end;
		private final Identifier preset;
		private final UUID target;

		public Cue(UUID id, Action action, double start, double end, Identifier preset, UUID target) {
			if (!Double.isFinite(start) || start < 0 || action == Action.INTERVAL && (!Double.isFinite(end) || end <= start)
					|| action == Action.STOP && target == null || action != Action.STOP && preset == null) {
				throw new IllegalArgumentException("发射片段定义无效。");
			}
			this.id = id;
			this.action = action;
			this.start = start;
			this.end = end;
			this.preset = preset;
			this.target = target;
		}
	}

	public interface Backend {
		Emitter start(Identifier preset);
	}

	public interface Emitter {
		void stop();

		void release();

		default boolean finished() {
			return false;
		}
	}
}
