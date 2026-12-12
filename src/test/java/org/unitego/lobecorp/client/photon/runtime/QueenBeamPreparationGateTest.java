package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.FXInstanceObject;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport;
import org.unitego.lobecorp.client.photon.playback.SpacetimeRiftEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.withSettings;

public class QueenBeamPreparationGateTest {
	private static final Identifier CHILD = Identifier.parse("lobecorp:child");
	private static final Identifier ROOT = Identifier.parse("lobecorp:root");

	@Test
	public void expiredFutureCannotPublishOrClearTheNewDeviceGeneration() throws InterruptedException {
		var clock = new AtomicLong();
		var scope = new QueenBeamResourcePreparation.Scope();
		var callbacks = new LinkedBlockingQueue<Runnable>();
		var oldFuture = new CompletableFuture<Void>();
		var previous = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 4, "old-device", 1, 0);
		var current = new QueenBeamResourcePreparation.Attempt(clock::get, 2, 5, "new-device", 2, 0);
		var published = new ArrayList<String>();
		assertTrue(scope.claim(previous));
		assertFalse(scope.claim(current));
		previous.nativeBatch(() -> oldFuture, callbacks::add, () -> published.add("old"));
		scope.cancel();
		assertTrue(scope.claim(current));
		current.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add,
				() -> current.enqueueBeam(CHILD, () -> published.add("new")));
		consume(callbacks);
		scope.drain();
		oldFuture.complete(null);
		consume(callbacks);
		assertEquals(List.of("new"), published);
		assertEquals(2, PhotonPrewarmReport.latest().get("generation").getAsLong());
		assertEquals("new-device", PhotonPrewarmReport.latest().get("device").getAsString());
	}

	@Test
	public void reloadFailureRequeuesAndReplacesThePendingAttemptBeforeItsFutureCompletes() throws InterruptedException {
		PhotonOwnedPreparationScheduler.reset();
		try {
			var clock = new AtomicLong();
			var scope = new QueenBeamResourcePreparation.Scope();
			var callbacks = new LinkedBlockingQueue<Runnable>();
			var oldFuture = new CompletableFuture<Void>();
			var kind = PhotonOwnedPreparationScheduler.Kind.QUEEN_BEAM;
			var oldTask = PhotonOwnedPreparationScheduler.begin(PhotonOwnedPreparationScheduler.enqueue(kind, null, 1));
			var old = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "device", 1, 0);
			old.currentWhen(() -> PhotonOwnedPreparationScheduler.current(oldTask, oldTask.revision()));
			assertTrue(scope.claim(old));
			var published = new ArrayList<String>();
			old.nativeBatch(() -> oldFuture, callbacks::add, () -> published.add("obsolete"));

			PhotonOwnedPreparationScheduler.resumeAfterReload(false);
			var task = PhotonOwnedPreparationScheduler.begin(PhotonOwnedPreparationScheduler.ready(kind, 0).getFirst());
			assertFalse(PhotonOwnedPreparationScheduler.current(oldTask, oldTask.revision()));
			var next = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "device", 2, 0);
			next.currentWhen(() -> PhotonOwnedPreparationScheduler.current(task, task.revision()));
			assertTrue(scope.claim(next));
			next.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add,
					() -> next.enqueue(() -> published.add("current"), false));
			consume(callbacks);
			scope.drain();
			oldFuture.complete(null);
			consume(callbacks);
			assertEquals(List.of("current"), published);
			assertEquals("COMPLETED", PhotonPrewarmReport.latest().get("state").getAsString());
			assertEquals(2, PhotonPrewarmReport.latest().get("attempt").getAsLong());
		} finally {
			PhotonOwnedPreparationScheduler.reset();
		}
	}

	@Test
	public void reloadFailureCancelsAlreadyQueuedWorkBeforeTheNextDispatch() throws InterruptedException {
		PhotonOwnedPreparationScheduler.reset();
		try {
			var clock = new AtomicLong();
			var scope = new QueenBeamResourcePreparation.Scope();
			var callbacks = new LinkedBlockingQueue<Runnable>();
			var kind = PhotonOwnedPreparationScheduler.Kind.QUEEN_BEAM;
			var oldTask = PhotonOwnedPreparationScheduler.begin(PhotonOwnedPreparationScheduler.enqueue(kind, null, 1));
			var old = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "same-device", 1, 0);
			old.currentWhen(() -> PhotonOwnedPreparationScheduler.current(oldTask, oldTask.revision()));
			assertTrue(scope.claim(old));
			var staleExecutions = new AtomicLong();
			old.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add, () -> {
				PhotonOwnedPreparationScheduler.ready(oldTask);
				old.enqueue(staleExecutions::incrementAndGet, false);
			});
			consume(callbacks);
			assertTrue(PhotonOwnedPreparationScheduler.ready(kind, 0).isEmpty());

			PhotonOwnedPreparationScheduler.resumeAfterReload(false);
			scope.drain();
			assertEquals(0, staleExecutions.get());
			assertEquals("CANCELLED", PhotonPrewarmReport.latest().get("state").getAsString());
			assertEquals(1, PhotonPrewarmReport.latest().get("attempt").getAsLong());

			var nextTask = PhotonOwnedPreparationScheduler.begin(PhotonOwnedPreparationScheduler.ready(kind, 0).getFirst());
			var next = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "same-device", 2, 0);
			next.currentWhen(() -> PhotonOwnedPreparationScheduler.current(nextTask, nextTask.revision()));
			assertTrue(scope.claim(next));
			var currentExecutions = new AtomicLong();
			next.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add,
					() -> next.enqueue(currentExecutions::incrementAndGet, false));
			consume(callbacks);
			scope.drain();
			assertEquals(1, currentExecutions.get());
			assertEquals(0, staleExecutions.get());
			assertEquals("COMPLETED", PhotonPrewarmReport.latest().get("state").getAsString());
			assertEquals(2, PhotonPrewarmReport.latest().get("attempt").getAsLong());
		} finally {
			PhotonOwnedPreparationScheduler.reset();
		}
	}

	@Test
	public void missingProductionRootsLeaveQueenUnavailableEvenWhenRiftCompletes() throws InterruptedException {
		assertTrue(QueenBeamResourcePreparation.beams().isEmpty());
		var clock = new AtomicLong();
		var scope = new QueenBeamResourcePreparation.Scope();
		var callbacks = new LinkedBlockingQueue<Runnable>();
		var run = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "device", 1, 0);
		run.expectBeams(true, QueenBeamResourcePreparation.beams());
		assertTrue(scope.claim(run));
		run.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add, () -> run.enqueue(() -> {}, false));
		consume(callbacks);
		scope.drain();
		assertFalse(run.beamsReady());
		var report = PhotonPrewarmReport.latest();
		assertEquals("PARTIAL", report.get("state").getAsString());
		assertEquals("queen_beam_release_root_unbound", report.get("reason").getAsString());

		var available = new QueenBeamResourcePreparation.Attempt(clock::get, 2, 2, "device", 2, 0);
		available.expectBeams(true, List.of(ROOT));
		assertTrue(scope.claim(available));
		available.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add, () ->
				QueenBeamResourcePreparation.prepare(available, ROOT, id -> new FX(), loaded -> {}));
		consume(callbacks);
		scope.drain();
		assertTrue(available.beamsReady());
		var completed = PhotonPrewarmReport.latest();
		assertEquals("COMPLETED", completed.get("state").getAsString());
		assertFalse(scope.invalidated(Set.of(Identifier.parse("lobecorp:unrelated")), Set.of(ROOT), 3));
		assertEquals(completed, PhotonPrewarmReport.latest());
		assertTrue(available.beamsReady());
		assertTrue(scope.invalidated(Set.of(ROOT), Set.of(ROOT), 3));
	}

	@Test
	public void nativeCacheMissDoesNotFallBackToSynchronousLoading() throws InterruptedException {
		try (var helper = mockStatic(FXHelper.class, withSettings().mockMaker(MockMakers.INLINE))) {
			var root = new FX();
			root.getFxData().objects().add(new FXInstanceObject(CHILD));
			helper.when(() -> FXHelper.getCachedFX(ROOT)).thenReturn(root);
			var clock = new AtomicLong();
			var callbacks = new LinkedBlockingQueue<Runnable>();
			var run = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "device", 1, 0);
			run.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add,
					() -> QueenBeamResourcePreparation.prepareCached(run, ROOT, loaded -> {}));
			consume(callbacks);
			run.drain();
			helper.verify(() -> FXHelper.getCachedFX(CHILD));
			helper.verify(() -> FXHelper.getFX(CHILD), never());
			helper.verify(() -> FXHelper.getFX(ROOT), never());
			assertEquals("PARTIAL", PhotonPrewarmReport.latest().get("state").getAsString());
		}
	}

	@Test
	public void oneMillisecondBudgetDefersIndependentItemsAndAllowsColdRiftAcquisition() throws InterruptedException {
		var clock = new AtomicLong();
		var scope = new QueenBeamResourcePreparation.Scope();
		var callbacks = new LinkedBlockingQueue<Runnable>();
		var nativeFuture = new CompletableFuture<Void>();
		var run = new QueenBeamResourcePreparation.Attempt(clock::get, 1, 1, "device", 1, 0);
		var published = new ArrayList<String>();
		assertTrue(scope.claim(run));
		run.nativeBatch(() -> nativeFuture, callbacks::add, () -> {
			run.enqueueBeam(CHILD, () -> {
				published.add("beam");
				clock.addAndGet(1_200_000);
			});
			run.enqueueBeam(CHILD, () -> published.add("duplicate"));
			run.enqueue(() -> published.add("rift"), false);
		});
		scope.drain();
		assertEquals(List.of(), published);
		var earlyRift = new FX();
		assertNotNull(SpacetimeRiftEffect.acquire(earlyRift).createRuntime());

		nativeFuture.complete(null);
		consume(callbacks);
		scope.drain();
		assertEquals(List.of("beam"), published);
		scope.drain();
		assertEquals(List.of("beam", "rift"), published);
		assertEquals(1, PhotonPrewarmReport.latest().get("owned_over_budget_items").getAsInt());
	}

	@Test
	public void sameChildCanBeReadAfterInvalidationAndFailureCanBeRetried() throws InterruptedException {
		var clock = new AtomicLong();
		var scope = new QueenBeamResourcePreparation.Scope();
		var callbacks = new LinkedBlockingQueue<Runnable>();
		var root = new FX();
		root.getFxData().objects().add(new FXInstanceObject(CHILD));
		var oldChild = new FX();
		var newChild = new FX();
		var source = new AtomicReference<>(oldChild);
		var published = new ArrayList<FX>();
		var reads = new ArrayList<Identifier>();
		prepareChild(scope, clock, callbacks, root, source, published, reads, 1, 1);
		assertTrue(scope.invalidated(Set.of(CHILD), Set.of(ROOT), 2));
		scope.cancel();
		source.set(null);
		prepareChild(scope, clock, callbacks, root, source, published, reads, 2, 2);
		assertEquals("PARTIAL", PhotonPrewarmReport.latest().get("state").getAsString());
		source.set(newChild);
		prepareChild(scope, clock, callbacks, root, source, published, reads, 2, 3);
		assertEquals(List.of(ROOT, CHILD, ROOT, CHILD, ROOT, CHILD), reads);
		assertEquals(List.of(root, oldChild, root, root, newChild), published);
		assertEquals("COMPLETED", PhotonPrewarmReport.latest().get("state").getAsString());
		assertEquals(3, PhotonPrewarmReport.latest().get("attempt").getAsLong());
	}

	private static void prepareChild(QueenBeamResourcePreparation.Scope scope, AtomicLong clock,
	                                 LinkedBlockingQueue<Runnable> callbacks, FX root, AtomicReference<FX> source,
	                                 List<FX> published, List<Identifier> reads, int generation, long attempt)
			throws InterruptedException {
		var run = new QueenBeamResourcePreparation.Attempt(clock::get, generation, generation, "device", attempt, 0);
		assertTrue(scope.claim(run));
		run.nativeBatch(() -> CompletableFuture.completedFuture(null), callbacks::add,
				() -> QueenBeamResourcePreparation.prepare(run, ROOT, id -> {
					reads.add(id);
					return id.equals(ROOT) ? root : source.get();
				}, published::add));
		consume(callbacks);
		scope.drain();
	}

	private static void consume(LinkedBlockingQueue<Runnable> callbacks) throws InterruptedException {
		var callback = callbacks.poll(5, TimeUnit.SECONDS);
		assertNotNull(callback);
		callback.run();
	}
}
