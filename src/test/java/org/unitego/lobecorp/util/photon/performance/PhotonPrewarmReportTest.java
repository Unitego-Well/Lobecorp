package org.unitego.lobecorp.util.photon.performance;

import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport.State;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhotonPrewarmReportTest {
	@Test
	void observesNativeIntervalAndAccountsForTheWholeOverBudgetItem() {
		var clock = new AtomicLong(10);
		var report = new PhotonPrewarmReport(clock::get, "rift", 3, "device", 2, 0);
		report.nativeStarted();
		clock.addAndGet(40);
		report.nativeFinished("completed");
		report.ownedWork(1_000_000, () -> clock.addAndGet(50));
		report.ownedWork(1_000_000, () -> clock.addAndGet(1_250_000));
		report.finish(State.PARTIAL);
		var snapshot = PhotonPrewarmReport.latest();
		assertEquals(1_250_100, snapshot.get("wall_ns").getAsLong());
		assertEquals(1_250_050, snapshot.get("owned_ns").getAsLong());
		assertEquals(1_250_000, snapshot.get("owned_max_item_ns").getAsLong());
		assertEquals(1, snapshot.get("owned_over_budget_items").getAsInt());
		assertEquals("PARTIAL", snapshot.get("state").getAsString());
		var upstream = snapshot.getAsJsonObject("native");
		assertEquals(40, upstream.get("observed_ns").getAsLong());
		assertEquals("unmeasurable", upstream.get("upload_ns").getAsString());
	}

	@Test
	void cancellingFreezesTheRunningNativeAttempt() {
		var clock = new AtomicLong(10);
		var report = new PhotonPrewarmReport(clock::get, "beam", 4, "device", 3, 0);
		report.nativeStarted();
		clock.addAndGet(25);
		report.finish(State.CANCELLED);
		report.nativeFinished("completed");
		report.finish(State.COMPLETED);
		var snapshot = PhotonPrewarmReport.latest();
		assertEquals("CANCELLED", snapshot.get("state").getAsString());
		assertEquals("cancelled", snapshot.getAsJsonObject("native").get("state").getAsString());
		assertEquals(25, snapshot.getAsJsonObject("native").get("observed_ns").getAsLong());
	}
}
