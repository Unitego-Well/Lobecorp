package org.unitego.lobecorp.client.photon.performance;

import com.google.gson.JsonObject;

import java.util.function.LongSupplier;

public final class PhotonPrewarmReport {
	public static final int FRAME_OVERLAP = 32;
	private static volatile JsonObject latest = new JsonObject();
	private static long activityRevision;
	private static int activeWork;

	public enum State { COMPLETED, PARTIAL, FAILED, CANCELLED }

	private final LongSupplier clock;
	private final String source;
	private final long generation;
	private final String device;
	private final long attempt;
	private final long queuedAt;
	private long nativeStarted;
	private long nativeDuration;
	private String nativeState = "not_started";
	private long ownedDuration;
	private long ownedMax;
	private int overBudget;
	private boolean finished;
	private String reason = "";

	public PhotonPrewarmReport(LongSupplier clock, String source, long generation, String device, long attempt, long queuedAt) {
		this.clock = clock;
		this.source = source;
		this.generation = generation;
		this.device = device;
		this.attempt = attempt;
		this.queuedAt = queuedAt;
	}

	public static JsonObject latest() {
		return latest.deepCopy();
	}

	public static void beginActivity() {
		activeWork++;
		activityRevision++;
	}

	public static void endActivity() {
		activeWork--;
		activityRevision++;
	}

	public static long activityRevision() {
		return activityRevision;
	}

	public static boolean working() {
		return activeWork > 0;
	}

	public void reason(String value) {
		reason = value;
	}

	public void nativeStarted() {
		nativeStarted = clock.getAsLong();
		nativeState = "running";
	}

	public void nativeFinished(String state) {
		if (nativeState.equals("running")) {
			nativeDuration = clock.getAsLong() - nativeStarted;
			nativeState = state;
		}
	}

	public void ownedWork(long budget, Runnable action) {
		long started = clock.getAsLong();
		beginActivity();
		try {
			action.run();
		} finally {
			endActivity();
			long elapsed = clock.getAsLong() - started;
			ownedDuration += elapsed;
			ownedMax = Math.max(ownedMax, elapsed);
			if (elapsed > budget) {
				overBudget++;
			}
		}
	}

	public void finish(State state) {
		if (finished) {
			return;
		}
		finished = true;
		nativeFinished("cancelled");
		var result = new JsonObject();
		result.addProperty("source", source);
		result.addProperty("generation", generation);
		result.addProperty("device", device);
		result.addProperty("attempt", attempt);
		result.addProperty("state", state.name());
		if (!reason.isEmpty()) {
			result.addProperty("reason", reason);
		}
		result.addProperty("wall_ns", clock.getAsLong() - queuedAt);
		result.addProperty("owned_ns", ownedDuration);
		result.addProperty("owned_max_item_ns", ownedMax);
		result.addProperty("owned_over_budget_items", overBudget);
		var upstream = new JsonObject();
		upstream.addProperty("state", nativeState);
		if (!nativeState.equals("not_started")) {
			upstream.addProperty("observed_ns", nativeDuration);
		}
		upstream.addProperty("decode_ns", "unmeasurable");
		upstream.addProperty("upload_ns", "unmeasurable");
		upstream.addProperty("driver_compile_ns", "unmeasurable");
		result.add("native", upstream);
		latest = result;
	}
}
