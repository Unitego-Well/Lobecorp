package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.FXInstanceObject;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport;
import org.unitego.lobecorp.client.photon.performance.PhotonPrewarmReport.State;
import org.unitego.lobecorp.client.photon.performance.PhotonRenderPrewarm.WorkQueue;
import org.unitego.lobecorp.client.photon.playback.SpacetimeRiftPlayback;
import org.unitego.lobecorp.client.photon.playback.spawn.PhotonChildSpawner;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;
import org.unitego.lobecorp.config.photon.playback.PhotonSpawnConfig;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.TheQueenOfHatredAnimationDefinitions;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class QueenBeamResourcePreparation {
	static final long TICK_BUDGET = 1_000_000L;
	private static final boolean ENABLED = !"false".equals(System.getProperty("lobecorp.photon.prewarmBeam", "true"));
	private static final Scope SCOPE = new Scope();
	private static Set<Identifier> dependencies = Set.of();
	private static long nextAttempt;
	private static long queuedAt;
	private static long readyRevision = -1;
	private static String readyDevice = "";

	private QueenBeamResourcePreparation() {
	}

	static List<Identifier> beams() {
		return List.of(TheQueenOfHatredAnimationDefinitions.LASER, TheQueenOfHatredAnimationDefinitions.LASER_PHASE_TWO,
						TheQueenOfHatredAnimationDefinitions.STAR_BEAM, TheQueenOfHatredAnimationDefinitions.STAR_BEAM_PHASE_TWO)
				.stream().map(LcAnimationDefinitions::resolve).filter(definition -> definition != null)
				.map(definition -> definition.effectId()).filter(id -> id != null).distinct().toList();
	}

	static boolean invalidate(Set<Identifier> changed) {
		var roots = new HashSet<>(ENABLED ? beams() : List.<Identifier>of());
		roots.add(SpacetimeRiftPlayback.resource());
		roots.addAll(dependencies);
		return SCOPE.invalidated(changed, roots, FXHelper.generation());
	}

	static void queued(long now, boolean fullReload) {
		SCOPE.cancel();
		if (fullReload) {
			dependencies = Set.of();
		}
		readyRevision = -1;
		queuedAt = now;
	}

	static void cancel() {
		SCOPE.cancel();
	}

	static void start(PhotonOwnedPreparationScheduler.Task task, BooleanSupplier current,
	                  Consumer<Runnable> publish, Runnable retry) {
		var roots = ENABLED ? beams() : List.<Identifier>of();
		var nativeRoots = new LinkedHashSet<>(roots);
		nativeRoots.add(SpacetimeRiftPlayback.resource());
		nativeRoots.addAll(dependencies);
		var device = PhotonOwnedEffectAssets.deviceIdentity();
		var run = new Attempt(System::nanoTime, task.revision(), FXHelper.generation(), device, ++nextAttempt, queuedAt);
		run.currentWhen(current);
		if (!SCOPE.claim(run)) {
			PhotonOwnedPreparationScheduler.cancel(task.id());
			return;
		}
		run.expectBeams(ENABLED, roots);
		run.completion = state -> {
			var known = new HashSet<Identifier>(state == State.COMPLETED ? Set.of() : dependencies);
			known.addAll(run.discovered);
			dependencies = Set.copyOf(known);
			if (run.beamsReady() && state != State.CANCELLED) {
				readyRevision = PhotonOwnedEffectResources.resourceRevision();
				readyDevice = run.device;
			}
			if (state == State.COMPLETED || run.missingBeamRoots && run.failures == 0 && state == State.PARTIAL) {
				PhotonOwnedPreparationScheduler.commit(task);
			} else if (state != State.CANCELLED) {
				queuedAt = System.nanoTime();
				retry.run();
			}
		};
		run.nativeBatch(() -> FXHelper.preload(nativeRoots), publish, () -> {
			if (!current.getAsBoolean()) {
				run.finish(State.CANCELLED);
				return;
			}
			if (run.nativeGeneration != FXHelper.generation() || !device.equals(PhotonOwnedEffectAssets.deviceIdentity())) {
				run.finish(State.CANCELLED);
				queuedAt = System.nanoTime();
				retry.run();
				return;
			}
			PhotonOwnedPreparationScheduler.ready(task);
			roots.forEach(id -> prepareCached(run, id, definition -> {
				if (PhotonRuntimeFactory.mode() != PhotonRuntimeFactory.Mode.NATIVE) {
					PhotonRuntimeFactory.prepare(definition);
				}
			}));
			run.enqueue(() -> {
				if (!SpacetimeRiftPlayback.prepareFirstPlayback()) {
					throw new IllegalStateException("时空裂隙资源未就绪");
				}
			}, false);
		});
	}

	static void prepareCached(Attempt run, Identifier id, Consumer<FX> publish) {
		prepare(run, id, FXHelper::getCachedFX, publish);
	}

	static void prepare(Attempt run, Identifier id, Function<Identifier, FX> load, Consumer<FX> publish) {
		run.enqueueBeam(id, () -> {
			var definition = load.apply(id);
			if (definition == null) {
				throw new IllegalStateException("技能资源不可用：" + id);
			}
			for (var object : definition.getFxData().objects()) {
				if (object instanceof PhotonChildSpawner child && child.config.source == PhotonSpawnConfig.Source.FX
						&& child.config.fxLocation != null) {
					prepare(run, child.config.fxLocation, load, publish);
				} else if (object instanceof FXInstanceObject instance && instance.getFx() != null) {
					prepare(run, instance.getFx(), load, publish);
				}
			}
			publish.accept(definition);
		});
	}

	static boolean tick() {
		var run = SCOPE.active;
		if (run != null && !run.finished && (run.nativeGeneration != FXHelper.generation()
				|| !run.device.equals(PhotonOwnedEffectAssets.deviceIdentity()))) {
			return false;
		}
		SCOPE.drain();
		return true;
	}

	public static boolean ready() {
		return !ENABLED || readyRevision == PhotonOwnedEffectResources.resourceRevision()
				&& readyDevice.equals(PhotonOwnedEffectAssets.deviceIdentity());
	}

	static final class Scope {
		private Attempt active;

		boolean claim(Attempt attempt) {
			if (active != null && !active.finished) {
				if (active.current.getAsBoolean()) {
					return false;
				}
				cancel();
			}
			active = attempt;
			return true;
		}

		void cancel() {
			if (active != null) {
				active.finish(State.CANCELLED);
				active = null;
			}
		}

		void drain() {
			if (active != null) {
				active.drain();
			}
		}

		boolean invalidated(Set<Identifier> changed, Set<Identifier> known, int nativeGeneration) {
			var dependencies = new HashSet<>(known);
			if (active != null) {
				dependencies.addAll(active.discovered);
			}
			return !Collections.disjoint(changed, dependencies)
					|| dependencies.stream().anyMatch(id -> changed.contains(FXHelper.fileLocation(id)))
					|| active != null && !active.finished && active.nativeGeneration != nativeGeneration;
		}
	}

	static final class Attempt {
		private final int nativeGeneration;
		private final String device;
		private final PhotonPrewarmReport report;
		private final WorkQueue<Boolean> queue;
		private final Set<Identifier> discovered = new HashSet<>();
		private Consumer<State> completion = ignored -> {};
		private BooleanSupplier current = () -> true;
		private boolean missingBeamRoots;
		private boolean nativeReady;
		private boolean finished;
		private int successes;
		private int failures;
		private int failedBeams;

		Attempt(LongSupplier clock, long generation, int nativeGeneration, String device, long attempt, long queuedAt) {
			this.nativeGeneration = nativeGeneration;
			this.device = device;
			report = new PhotonPrewarmReport(clock, "queen_beam_and_registered_rift", generation, device, attempt, queuedAt);
			queue = new WorkQueue<>(clock, failure -> Lobecorp.LOGGER.warn("Effect prewarm task failed", failure));
		}

		void nativeBatch(Supplier<CompletableFuture<Void>> preload, Consumer<Runnable> publish, Runnable ready) {
			report.nativeStarted();
			PhotonPrewarmReport.beginActivity();
			CompletableFuture.supplyAsync(() -> {
				preload.get().join();
				return true;
			}).whenComplete((ignored, failure) -> publish.accept(() -> {
				PhotonPrewarmReport.endActivity();
				if (!ensureCurrent()) {
					return;
				}
				report.nativeFinished(failure == null ? "completed" : "failed");
				if (failure != null) {
					finish(State.FAILED);
					return;
				}
				nativeReady = true;
				ready.run();
			}));
		}

		void expectBeams(boolean enabled, List<Identifier> roots) {
			missingBeamRoots = enabled && roots.isEmpty();
			if (missingBeamRoots) {
				report.reason("queen_beam_release_root_unbound");
			}
		}

		boolean beamsReady() {
			return finished && nativeReady && !missingBeamRoots && failedBeams == 0;
		}

		void currentWhen(BooleanSupplier predicate) {
			current = predicate;
		}

		void enqueue(Runnable action, boolean beam) {
			queue.addLast(beam, this::ensureCurrent, () -> report.ownedWork(TICK_BUDGET, () -> {
				try {
					action.run();
					successes++;
				} catch (RuntimeException failure) {
					failures++;
					if (beam) {
						failedBeams++;
					}
					throw failure;
				}
			}));
		}

		void enqueueBeam(Identifier id, Runnable action) {
			if (discovered.add(id)) {
				enqueue(action, true);
			}
		}

		void drain() {
			if (!ensureCurrent() || !nativeReady) {
				return;
			}
			queue.drain(TICK_BUDGET);
			if (ensureCurrent() && queue.isEmpty()) {
				finish(failures == 0 && !missingBeamRoots ? State.COMPLETED : successes == 0 ? State.FAILED : State.PARTIAL);
			}
		}

		private boolean ensureCurrent() {
			if (!finished && !current.getAsBoolean()) {
				finish(State.CANCELLED);
			}
			return !finished;
		}

		void finish(State state) {
			if (!finished) {
				finished = true;
				queue.clear();
				report.finish(state);
				completion.accept(state);
			}
		}
	}
}
