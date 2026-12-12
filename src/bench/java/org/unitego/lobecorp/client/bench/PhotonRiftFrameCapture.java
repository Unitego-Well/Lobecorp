package org.unitego.lobecorp.client.bench;

import com.google.gson.JsonObject;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Consumer;

/// 热路径只读取时钟并写入预分配数组。每 64 帧抽测一次采集器回调，落盘在采集停止后执行。
public final class PhotonRiftFrameCapture {
	private static final int CAPACITY = 16_384;
	private static final int COST_SAMPLE_MASK = 63;
	private final Consumer<RenderFrameEvent.Pre> frameListener = this::frame;
	private final long[] timestamps = new long[CAPACITY];
	private final long[] renders;
	private final long[] callbackCosts = new long[CAPACITY];
	private int size;
	private int dropped;
	private boolean active;
	private boolean attached;
	private long startedNs;
	private long startedMs;
	private long stoppedNs;
	private long stoppedMs;

	public PhotonRiftFrameCapture(boolean detailed) {
		renders = detailed ? new long[CAPACITY] : null;
	}

	public void attach() {
		NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, frameListener);
		attached = true;
	}

	public void detach() {
		if (attached) {
			NeoForge.EVENT_BUS.unregister(frameListener);
			attached = false;
		}
	}

	public void start() {
		startedNs = System.nanoTime();
		startedMs = System.currentTimeMillis();
		active = true;
	}

	public void stop() {
		active = false;
		stoppedNs = System.nanoTime();
		stoppedMs = System.currentTimeMillis();
	}

	public int frameCount() {
		return size;
	}

	private void frame(RenderFrameEvent.Pre event) {
		if (!active) {
			return;
		}
		if (size == CAPACITY) {
			dropped++;
			return;
		}
		long now = System.nanoTime();
		int index = size++;
		timestamps[index] = now;
		if ((index & COST_SAMPLE_MASK) == 0) {
			callbackCosts[index] = System.nanoTime() - now;
		}
	}

	public void render() {
		if (active && size > 0 && dropped == 0) {
			renders[size - 1] = System.nanoTime() - timestamps[size - 1];
		}
	}

	public JsonObject summary() {
		var json = new JsonObject();
		json.addProperty("started_ns", startedNs);
		json.addProperty("started_epoch_ms", startedMs);
		json.addProperty("stopped_ns", stoppedNs);
		json.addProperty("stopped_epoch_ms", stoppedMs);
		json.addProperty("frames", size);
		json.addProperty("dropped_frames", dropped);
		return json;
	}

	public String csv() {
		var csv = new StringBuilder("start_ns,render_ns,frame_callback_sample_ns\n");
		for (int index = 0; index < size; index++) {
			csv.append(timestamps[index]).append(',');
			if (renders != null) {
				csv.append(renders[index]);
			}
			csv.append(',');
			if ((index & COST_SAMPLE_MASK) == 0) {
				csv.append(callbackCosts[index]);
			}
			csv.append('\n');
		}
		return csv.toString();
	}
}
