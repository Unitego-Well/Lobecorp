package org.unitego.lobecorp.client.bench;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.horde.HordeLayerCulling;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/// Bench 采集一次浪潮绘制的 CPU 时间和成功提交的逻辑实例数。整帧 GPU 时间由帧采集器独立提供。
public class HordeDrawCapture {
	private static @Nullable HordeDrawCapture active;

	private final @Nullable Path destination;
	private final List<Frame> frames = new ArrayList<>();
	private Phase phase = Phase.SETUP;
	private @Nullable IterationWork iteration;
	private long instances;
	private long failures;
	private long positiveMeasureFrames;
	private @Nullable String layerFailure;
	private @Nullable String layerStatus;

	private HordeDrawCapture(@Nullable Path destination) {
		this.destination = destination;
	}

	public static HordeDrawCapture start(@Nullable Path destination) {
		if (active != null) {
			throw new IllegalStateException("已有浪潮绘制基准正在采集");
		}

		active = new HordeDrawCapture(destination);
		return active;
	}

	public static @Nullable HordeDrawCapture active() {
		return active;
	}

	public void phase(Phase phase) {
		this.phase = phase;
	}

	public long beginDraw() {
		if (!recordsFrames()) {
			return 0;
		}

		instances = 0;
		iteration = null;
		return System.nanoTime();
	}

	public boolean recordsFrames() {
		return destination != null;
	}

	public void submitted(long count) {
		instances += count;
	}

	public void endDraw(long start, boolean failed) {
		if (failed) {
			failures++;
		}

		if (recordsFrames()) {
			frames.add(new Frame(start, System.nanoTime() - start, phase, instances, failed, iteration));
			if (!failed && phase == Phase.MEASURE && instances > 0) {
				positiveMeasureFrames++;
			}
		}
	}

	public void layerResult(HordeLayerCulling.Result result) {
		layerStatus = result.status();
		if (!result.supported()) {
			layerFailure = result.status();
		}
	}

	/// 仅 A 迭代矩阵的专用 Mixin 在实际 LOD 分支和深度绘制提交点调用。
	public IterationWork iteration() {
		if (iteration == null) {
			iteration = new IterationWork();
		}
		return iteration;
	}

	public long instances() {
		return instances;
	}

	public long failures() {
		return failures;
	}

	public long positiveMeasureFrames() {
		return positiveMeasureFrames;
	}

	public @Nullable String layerFailure() {
		return layerFailure;
	}

	public @Nullable String layerStatus() {
		return layerStatus;
	}

	public void close() {
		if (active == this) {
			active = null;
		}
	}

	public Path finish() throws IOException {
		close();
		if (destination == null) {
			throw new IllegalStateException("此场景只观察绘制失败，不导出采样文件");
		}

		var gson = new Gson();
		Files.createDirectories(destination.getParent());
		try (var writer = Files.newBufferedWriter(destination)) {
			var header = new JsonObject();
			header.addProperty("schema", 1);
			header.addProperty("scope", "horde_draw");
			header.addProperty("frames", frames.size());
			writer.write(gson.toJson(header));
			writer.newLine();
			for (var frame : frames) {
				writer.write(gson.toJson(frame));
				writer.newLine();
			}
		}

		return destination;
	}

	public static class IterationWork {
		@SerializedName("lodSelectedTests")
		private long lodSelectedTests;
		@SerializedName("depthTargetPixels")
		private long depthTargetPixels;
		@SerializedName("depthUpdatedPixels")
		private long depthUpdatedPixels;

		public void selected(int count) {
			lodSelectedTests += count;
		}

		public void depth(int width, int height, int updatedWidth, int updatedHeight) {
			depthTargetPixels += (long) width * height;
			depthUpdatedPixels += (long) updatedWidth * updatedHeight;
		}
	}

	public enum Phase {SETUP, STABILIZE, WARMUP, MEASURE, VERIFY, TEARDOWN}

	private record Frame(long nanoTime, long cpuNanos, Phase phase, long drawnInstances, boolean failed,
	                     @Nullable IterationWork iteration) {
	}
}
