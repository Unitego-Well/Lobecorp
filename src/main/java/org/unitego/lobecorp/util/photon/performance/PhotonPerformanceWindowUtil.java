package org.unitego.lobecorp.util.photon.performance;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;
import org.unitego.lobecorp.client.photon.performance.PhotonPerformanceTraceUtil;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport;
import org.unitego.lobecorp.util.photon.performance.PhotonPerformanceReportUtil.Frames;
import org.unitego.lobecorp.client.photon.performance.PhotonPerformanceTraceUtil.*;

import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/// 只分析冻结捕获；边界调用只计墙钟交集，不按比例伪造自身耗时、分配或 GPU 时间。
public class PhotonPerformanceWindowUtil {
	public static Bounds bounds(Frames frames, int firstFrame, int lastFrame) {
		if (firstFrame < 1 || lastFrame < firstFrame || lastFrame >= frames.count()) {
			throw new IllegalArgumentException("invalid_frame_window");
		}
		// intervals[i] 属于 heads[i-1] → heads[i]；不能错用事件开始时的帧号。
		return new Bounds(firstFrame, lastFrame, frames.originNs() + frames.heads()[firstFrame - 1],
				frames.originNs() + frames.heads()[lastFrame]);
	}

	public static FrameMetrics frameMetrics(Frames frames, int firstFrame, int lastFrame) {
		bounds(frames, firstFrame, lastFrame);
		int excluded = 0;
		for (int frame = firstFrame; frame <= lastFrame; frame++) {
			if (overlapsPrewarm(frames, frame)) {
				excluded++;
			}
		}
		return new FrameMetrics(distribution(frames, frames.intervals(), firstFrame, lastFrame, 0),
				distribution(frames, frames.cpu(), firstFrame, lastFrame, -1),
				distribution(frames, frames.gpu(), firstFrame, lastFrame, -1),
				distribution(frames, frames.allocations(), firstFrame, lastFrame, 0), excluded);
	}

	public static Result analyze(Capture capture, Frames frames, List<JsonObject> gpuSamples,
	                             int firstFrame, int lastFrame, BooleanSupplier cancelled) {
		var bounds = bounds(frames, firstFrame, lastFrame);
		var cpu = new LinkedHashMap<Key, CpuAccumulator>();
		var retention = new ArrayList<Retention>();
		boolean detailed = capture.view().mode() != Mode.OVERVIEW;
		for (var thread : capture.threads()) {
			check(cancelled);
			retention.add(thread.retention());
			if (detailed) {
				thread.forEachEvent(bounds.fromNs(), bounds.toNs(), event -> {
					check(cancelled);
					var key = new Key(thread.threadId(), event.node(), event.stage());
					cpu.computeIfAbsent(key, _ -> new CpuAccumulator(thread.threadId(), thread.threadName(), event.node(), event.stage()))
							.add(event, bounds);
				});
			}
		}
		var cpuRows = cpu.values().stream().map(CpuAccumulator::row)
				.sorted(Comparator.comparingLong(CpuRow::knownSelfNs).reversed()).toList();
		var peaks = capture.view().aggregates().stream().map(PhotonPerformanceTraceUtil.Aggregate::maximumEvent)
				.filter(event -> event != null && event.completed() && event.startNs() < bounds.toNs() && event.endNs() > bounds.fromNs()).toList();
		var gpu = new LinkedHashMap<GpuKey, GpuAccumulator>();
		var gpuPeaks = new ArrayList<JsonObject>();
		long partial = 0;
		long unknown = 0;
		for (var sample : gpuSamples) {
			check(cancelled);
			if ("aggregate".equals(string(sample, "record_type"))) {
				var maximum = sample.get("maximum_sample");
				if (maximum != null && maximum.isJsonObject() && overlapsSubmission(maximum.getAsJsonObject(), bounds)) {
					gpuPeaks.add(maximum.getAsJsonObject().deepCopy());
				}
				continue;
			}
			if (!"sample".equals(string(sample, "record_type"))) {
				continue;
			}
			long from = number(sample, "cpu_submit_begin_ns", -1);
			long to = number(sample, "cpu_submit_end_ns", -1);
			if (from < 0 || to < from) {
				unknown++;
				continue;
			}
			if (from >= bounds.toNs() || to <= bounds.fromNs()) {
				continue;
			}
			if (from < bounds.fromNs() || to > bounds.toNs()) {
				partial++;
				continue;
			}
			var key = new GpuKey(string(sample, "pass"), (int) number(sample, "node_id", 0), string(sample, "ownership"));
			gpu.computeIfAbsent(key, GpuAccumulator::new).add(sample);
		}
		var gpuRows = gpu.values().stream().map(GpuAccumulator::row)
				.sorted(Comparator.comparingLong(GpuRow::sumNs).reversed()).toList();
		var marks = capture.view().marks().stream()
				.filter(mark -> mark.timeNs() >= bounds.fromNs() && mark.timeNs() < bounds.toNs()).toList();
		check(cancelled);
		return new Result(capture.view().sessionId(), bounds, frameMetrics(frames, firstFrame, lastFrame), detailed,
				cpuRows, gpuRows, marks, List.copyOf(retention), peaks, List.copyOf(gpuPeaks), partial, unknown,
				capture.view().dropped(), capture.view().overwritten(), capture.view().incomplete());
	}

	/// 图表每个时间桶保留最高帧间隔，避免均值掩盖一次长帧；返回对应的原始帧索引。
	public static int[] chartFrames(Frames frames, int buckets) {
		if (frames.count() < 2 || buckets <= 0) {
			return new int[0];
		}
		int count = Math.min(buckets, frames.count() - 1);
		int[] result = new int[count];
		long first = frames.heads()[0];
		long duration = Math.max(1, frames.heads()[frames.count() - 1] - first);
		for (int frame = 1; frame < frames.count(); frame++) {
			int bucket = Math.min(count - 1, (int) ((frames.heads()[frame] - first) / (double) duration * count));
			if (result[bucket] == 0 || frames.intervals()[frame] > frames.intervals()[result[bucket]]) {
				result[bucket] = frame;
			}
		}
		return Arrays.stream(result).filter(value -> value > 0).toArray();
	}

	private static boolean overlapsPrewarm(Frames frames, int endingFrame) {
		return (frames.flags()[endingFrame] & PhotonPrewarmReport.FRAME_OVERLAP) != 0;
	}

	private static Distribution distribution(Frames frames, long[] values, int first, int last, int offset) {
		long[] retained = new long[last - first + 1];
		int count = 0;
		long sum = 0;
		int missing = 0;
		for (int frame = first; frame <= last; frame++) {
			if (overlapsPrewarm(frames, frame)) {
				continue;
			}
			long value = values[frame + offset];
			if (value >= 0) {
				retained[count++] = value;
				sum += value;
			} else {
				missing++;
			}
		}
		if (count == 0) {
			return new Distribution(0, missing, null, null, null, null);
		}
		Arrays.sort(retained, 0, count);
		return new Distribution(count, missing, sum, retained[count - 1],
				retained[(int) Math.ceil(count * .95) - 1], retained[(int) Math.ceil(count * .99) - 1]);
	}

	private static void check(BooleanSupplier cancelled) {
		if (Thread.currentThread().isInterrupted() || cancelled.getAsBoolean()) {
			throw new CancellationException();
		}
	}

	private static boolean overlapsSubmission(JsonObject value, Bounds bounds) {
		long from = number(value, "cpu_submit_begin_ns", -1);
		long to = number(value, "cpu_submit_end_ns", -1);
		return from >= 0 && to >= from && from < bounds.toNs() && to > bounds.fromNs();
	}

	private static String string(JsonObject object, String name) {
		var value = object.get(name);
		return value == null || value.isJsonNull() ? "" : value.getAsString();
	}

	private static long number(JsonObject object, String name, long fallback) {
		var value = object.get(name);
		return value == null || value.isJsonNull() ? fallback : value.getAsLong();
	}

	public static final class Bounds {
		private final int firstFrame, lastFrame;
		private final long fromNs, toNs;

		public Bounds(int firstFrame, int lastFrame, long fromNs, long toNs) {
			this.firstFrame = firstFrame;
			this.lastFrame = lastFrame;
			this.fromNs = fromNs;
			this.toNs = toNs;
		}

		public int firstFrame() { return firstFrame; }
		public int lastFrame() { return lastFrame; }
		public long fromNs() { return fromNs; }
		public long toNs() { return toNs; }
	}

	public static final class Distribution {
		private final int samples, missing;
		private final @Nullable Long sum, maximum, p95, p99;

		public Distribution(int samples, int missing, @Nullable Long sum, @Nullable Long maximum,
		                    @Nullable Long p95, @Nullable Long p99) {
			this.samples = samples;
			this.missing = missing;
			this.sum = sum;
			this.maximum = maximum;
			this.p95 = p95;
			this.p99 = p99;
		}

		public int samples() { return samples; }
		public int missing() { return missing; }
		public @Nullable Long sum() { return sum; }
		public @Nullable Long maximum() { return maximum; }
		public @Nullable Long p95() { return p95; }
		public @Nullable Long p99() { return p99; }
	}

	public static final class FrameMetrics {
		private final Distribution intervals, cpu, gpu, allocations;
		private final int prewarmExcluded;

		public FrameMetrics(Distribution intervals, Distribution cpu, Distribution gpu, Distribution allocations, int prewarmExcluded) {
			this.intervals = intervals;
			this.cpu = cpu;
			this.gpu = gpu;
			this.allocations = allocations;
			this.prewarmExcluded = prewarmExcluded;
		}

		public Distribution intervals() { return intervals; }
		public Distribution cpu() { return cpu; }
		public Distribution gpu() { return gpu; }
		public Distribution allocations() { return allocations; }
		public int prewarmExcluded() { return prewarmExcluded; }
	}

	public static final class CpuRow {
		private final long threadId;
		private final String threadName;
		private final int node;
		private final Stage stage;
		private final long fullCalls, partialCalls, incomplete, failed, inclusiveOverlapNs, knownSelfNs;
		private final long maximumFullNs, allocationSamples, knownSelfAllocatedBytes, cpuSamples, knownInclusiveThreadCpuNs;

		public CpuRow(long threadId, String threadName, int node, Stage stage, long fullCalls, long partialCalls,
		              long incomplete, long failed, long inclusiveOverlapNs, long knownSelfNs, long maximumFullNs,
		              long allocationSamples, long knownSelfAllocatedBytes, long cpuSamples, long knownInclusiveThreadCpuNs) {
			this.threadId = threadId;
			this.threadName = threadName;
			this.node = node;
			this.stage = stage;
			this.fullCalls = fullCalls;
			this.partialCalls = partialCalls;
			this.incomplete = incomplete;
			this.failed = failed;
			this.inclusiveOverlapNs = inclusiveOverlapNs;
			this.knownSelfNs = knownSelfNs;
			this.maximumFullNs = maximumFullNs;
			this.allocationSamples = allocationSamples;
			this.knownSelfAllocatedBytes = knownSelfAllocatedBytes;
			this.cpuSamples = cpuSamples;
			this.knownInclusiveThreadCpuNs = knownInclusiveThreadCpuNs;
		}

		public long threadId() { return threadId; }
		public String threadName() { return threadName; }
		public int node() { return node; }
		public Stage stage() { return stage; }
		public long fullCalls() { return fullCalls; }
		public long partialCalls() { return partialCalls; }
		public long incomplete() { return incomplete; }
		public long failed() { return failed; }
		public long inclusiveOverlapNs() { return inclusiveOverlapNs; }
		public long knownSelfNs() { return knownSelfNs; }
		public long maximumFullNs() { return maximumFullNs; }
		public long allocationSamples() { return allocationSamples; }
		public long knownSelfAllocatedBytes() { return knownSelfAllocatedBytes; }
		public long cpuSamples() { return cpuSamples; }
		public long knownInclusiveThreadCpuNs() { return knownInclusiveThreadCpuNs; }

		@Override
		public String toString() {
			return "CpuRow[threadId=" + threadId + ", threadName=" + threadName + ", node=" + node + ", stage=" + stage
					+ ", fullCalls=" + fullCalls + ", partialCalls=" + partialCalls + ", incomplete=" + incomplete
					+ ", failed=" + failed + ", inclusiveOverlapNs=" + inclusiveOverlapNs + ", knownSelfNs=" + knownSelfNs
					+ ", maximumFullNs=" + maximumFullNs + ", allocationSamples=" + allocationSamples
					+ ", knownSelfAllocatedBytes=" + knownSelfAllocatedBytes + ", cpuSamples=" + cpuSamples
					+ ", knownInclusiveThreadCpuNs=" + knownInclusiveThreadCpuNs + "]";
		}
	}

	public static final class GpuRow {
		private final String pass, ownership;
		private final int node;
		private final long measured, unavailable, sumNs, maximumNs;

		public GpuRow(String pass, int node, String ownership, long measured, long unavailable, long sumNs, long maximumNs) {
			this.pass = pass;
			this.node = node;
			this.ownership = ownership;
			this.measured = measured;
			this.unavailable = unavailable;
			this.sumNs = sumNs;
			this.maximumNs = maximumNs;
		}

		public String pass() { return pass; }
		public int node() { return node; }
		public String ownership() { return ownership; }
		public long measured() { return measured; }
		public long unavailable() { return unavailable; }
		public long sumNs() { return sumNs; }
		public long maximumNs() { return maximumNs; }

		@Override
		public String toString() {
			return "GpuRow[pass=" + pass + ", node=" + node + ", ownership=" + ownership + ", measured=" + measured
					+ ", unavailable=" + unavailable + ", sumNs=" + sumNs + ", maximumNs=" + maximumNs + "]";
		}
	}

	public static final class Result {
		private final long sessionId;
		private final Bounds bounds;
		private final FrameMetrics frames;
		private final boolean detailedCpu;
		private final List<CpuRow> cpu;
		private final List<GpuRow> gpu;
		private final List<Mark> marks;
		private final List<Retention> retention;
		private final List<Event> cpuPeakHints;
		private final List<JsonObject> gpuPeakHints;
		private final long gpuPartial, gpuUnknownSubmission, globalDropped, globalOverwritten, globalIncomplete;

		public Result(long sessionId, Bounds bounds, FrameMetrics frames, boolean detailedCpu, List<CpuRow> cpu,
		              List<GpuRow> gpu, List<Mark> marks, List<Retention> retention, List<Event> cpuPeakHints,
		              List<JsonObject> gpuPeakHints, long gpuPartial, long gpuUnknownSubmission, long globalDropped,
		              long globalOverwritten, long globalIncomplete) {
			this.sessionId = sessionId;
			this.bounds = bounds;
			this.frames = frames;
			this.detailedCpu = detailedCpu;
			this.cpu = cpu;
			this.gpu = gpu;
			this.marks = marks;
			this.retention = retention;
			this.cpuPeakHints = cpuPeakHints;
			this.gpuPeakHints = gpuPeakHints;
			this.gpuPartial = gpuPartial;
			this.gpuUnknownSubmission = gpuUnknownSubmission;
			this.globalDropped = globalDropped;
			this.globalOverwritten = globalOverwritten;
			this.globalIncomplete = globalIncomplete;
		}

		public long sessionId() { return sessionId; }
		public Bounds bounds() { return bounds; }
		public FrameMetrics frames() { return frames; }
		public boolean detailedCpu() { return detailedCpu; }
		public List<CpuRow> cpu() { return cpu; }
		public List<GpuRow> gpu() { return gpu; }
		public List<Mark> marks() { return marks; }
		public List<Retention> retention() { return retention; }
		public List<Event> cpuPeakHints() { return cpuPeakHints; }
		public List<JsonObject> gpuPeakHints() { return gpuPeakHints; }
		public long gpuPartial() { return gpuPartial; }
		public long gpuUnknownSubmission() { return gpuUnknownSubmission; }
		public long globalDropped() { return globalDropped; }
		public long globalOverwritten() { return globalOverwritten; }
		public long globalIncomplete() { return globalIncomplete; }
	}

	private static final class Key {
		private final long thread;
		private final int node;
		private final Stage stage;

		private Key(long thread, int node, Stage stage) {
			this.thread = thread;
			this.node = node;
			this.stage = stage;
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Key key && thread == key.thread && node == key.node && stage == key.stage;
		}

		@Override
		public int hashCode() {
			return Objects.hash(thread, node, stage);
		}
	}

	private static final class GpuKey {
		private final String pass, ownership;
		private final int node;

		private GpuKey(String pass, int node, String ownership) {
			this.pass = pass;
			this.node = node;
			this.ownership = ownership;
		}

		private String pass() { return pass; }
		private int node() { return node; }
		private String ownership() { return ownership; }

		@Override
		public boolean equals(Object other) {
			return other instanceof GpuKey key && node == key.node && pass.equals(key.pass) && ownership.equals(key.ownership);
		}

		@Override
		public int hashCode() {
			return Objects.hash(pass, node, ownership);
		}
	}

	static class CpuAccumulator {
		private final long thread;
		private final String name;
		private final int node;
		private final Stage stage;
		private long full, partial, incomplete, failed, overlap, self, maximum, allocationSamples, allocation, cpuSamples, cpu;

		CpuAccumulator(long thread, String name, int node, Stage stage) {
			this.thread = thread;
			this.name = name;
			this.node = node;
			this.stage = stage;
		}

		void add(Event event, Bounds bounds) {
			if (event.startNs() >= bounds.toNs()) {
				return;
			}
			if (!event.completed()) {
				incomplete++;
				return;
			}
			if (event.endNs() < bounds.fromNs() || event.endNs() == bounds.fromNs() && event.startNs() < bounds.fromNs()
					|| event.endNs() < event.startNs()) {
				return;
			}
			overlap += Math.min(event.endNs(), bounds.toNs()) - Math.max(event.startNs(), bounds.fromNs());
			if (event.failed()) {
				failed++;
			}
			if (event.startNs() < bounds.fromNs() || event.endNs() > bounds.toNs()) {
				partial++;
				return;
			}
			full++;
			self += event.selfNs();
			maximum = Math.max(maximum, event.endNs() - event.startNs());
			if (event.selfAllocatedBytes() >= 0) {
				allocationSamples++;
				allocation += event.selfAllocatedBytes();
			}
			if (event.threadCpuNs() >= 0) {
				cpuSamples++;
				cpu += event.threadCpuNs();
			}
		}

		CpuRow row() {
			return new CpuRow(thread, name, node, stage, full, partial, incomplete, failed, overlap, self,
					maximum, allocationSamples, allocation, cpuSamples, cpu);
		}
	}

	private static class GpuAccumulator {
		private final GpuKey key;
		private long measured, unavailable, sum, maximum;

		private GpuAccumulator(GpuKey key) {
			this.key = key;
		}

		private void add(JsonObject sample) {
			long duration = number(sample, "duration_ns", -1);
			if (!"measured".equals(string(sample, "status")) || duration < 0) {
				unavailable++;
				return;
			}
			measured++;
			sum += duration;
			maximum = Math.max(maximum, duration);
		}

		private GpuRow row() {
			return new GpuRow(key.pass(), key.node(), key.ownership(), measured, unavailable, sum, maximum);
		}
	}
}
