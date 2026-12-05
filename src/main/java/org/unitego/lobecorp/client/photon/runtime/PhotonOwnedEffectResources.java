package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.gameobject.emitter.data.fixer.PhotonFXProjectDataFixer;
import com.lowdragmc.photon.gui.editor.FXProject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.resource.ContextAwareReloadListener;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.PhotonNamedController;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceDocument;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceLimits;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceReader;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// 仅准备显式登记的自有组件数据；不持有世界、实体或运行租约。
@NullMarked
public class PhotonOwnedEffectResources extends ContextAwareReloadListener implements PreparableReloadListener {
	private static final Map<Identifier, Map<String, Identifier>> REGISTRATIONS = new LinkedHashMap<>();
	private static final Map<SourceKey, Prepared> AUTHORING = new ConcurrentHashMap<>();
	private static final Map<SourceKey, Map<Identifier, String>> DEPENDENCY_SOURCES = new LinkedHashMap<>();
	private static final Map<SourceKey, PendingSnapshot> PENDING_SNAPSHOTS = new LinkedHashMap<>();
	private static final long DEVICE_RETRY_DELAY_NANOS = 1_000_000_000L;
	private static final Map<SourceKey, Map<Identifier, FX>> RESOLVED = new LinkedHashMap<>();
	private static final Map<Identifier, Map<String, Identifier>> SNAPSHOT_COMPONENTS = new LinkedHashMap<>();
	private static final AtomicLong DISPATCH_GENERATION = new AtomicLong();
	private static final AtomicInteger FULL_CACHE_REVISION = new AtomicInteger();
	private static final Map<Identifier, Consumer<Prepared>> DEFINITION_PREPARERS = new LinkedHashMap<>();
	private static final Map<Identifier, Consumer<SourceKey>> DEFINITION_INVALIDATORS = new LinkedHashMap<>();
	private static volatile Map<Identifier, Result> exported = Map.of();
	// 设备失败不丢弃已读取的独占CPU快照；对外Result仍只有READY携带成果。
	private static Map<Identifier, Prepared> exportedDefinitions = Map.of();
	private static @Nullable SourceKey resolvingSource;
	private static volatile boolean preparing;
	private static volatile String reloadFailure = "";
	private static volatile long generation;
	private static long prewarmGeneration;
	private static int nativeFXGeneration = -1;
	// 绑定准备发布时的设备凭据；首帧无基线时只等待发布，不据此重复准备。
	private static @Nullable String observedDeviceIdentity;
	private static volatile boolean deviceDirty;
	private static long authoringRevision;
	private static volatile boolean dispatchInFlight;
	private static boolean exportedDataRetry;

	public static synchronized void registerDefinitionPreparation(Identifier id, Consumer<Prepared> prepare, Consumer<SourceKey> invalidate) {
		DEFINITION_PREPARERS.putIfAbsent(id, prepare);
		DEFINITION_INVALIDATORS.putIfAbsent(id, invalidate);
	}

	/// 在客户端使用当前有效资源包视图恢复独立定义；不会建立运行实例。
	public static FX resolveDefinition(Identifier id, SourceKey source) {
		requireClientThread();
		boolean scoped = source.equals(resolvingSource);
		var cache = scoped ? RESOLVED.computeIfAbsent(source, _ -> new LinkedHashMap<>()) : null;
		if (cache != null && cache.containsKey(id)) {
			return cache.get(id);
		}
		try {
			var component = readComponent(Minecraft.getInstance().getResourceManager(), id);
			if (scoped) {
				DEPENDENCY_SOURCES.computeIfAbsent(source, _ -> new LinkedHashMap<>()).put(id, component.sourcePack() + ":" + component.resource());
			}
			var tag = component.definition();
			int version = tag.getIntOr("version", FXProject.VERSION);
			if (version > FXProject.VERSION) {
				throw new IllegalArgumentException("子特效版本高于当前Photon：" + id);
			}
			if (version < FXProject.VERSION) {
				var wrapper = new CompoundTag();
				wrapper.put("fx", tag);
				tag = PhotonFXProjectDataFixer.INSTANCE.applyFixes(version, FXProject.VERSION, wrapper).getCompoundOrEmpty("fx");
			}
			var result = new FX();
			result.deserializeNBT(Platform.getFrozenRegistry(), tag);
			result.setFxLocation(id);
			if (scoped) {
				for (var object : result.getFxData().objects()) {
					if (object instanceof PhotonNamedController controller) {
						controller.preparePlaybackDefinition();
						PhotonNamedController.compileDefinition(controller.definition(), controller.source()).install(controller);
					}
				}
			}
			if (cache != null) {
				cache.put(id, result);
			}
			return result;
		} catch (IOException failure) {
			throw new UncheckedIOException("自有子资源恢复失败：" + id, failure);
		}
	}

	private static void prepareDefinitions(Prepared prepared) {
		var prepare = DEFINITION_PREPARERS.get(prepared.source().effectId());
		if (prepare != null) {
			PhotonOwnedEffectAssets.invalidate(prepared.source());
			DEPENDENCY_SOURCES.remove(prepared.source());
			RESOLVED.remove(prepared.source());
			var previousSource = resolvingSource;
			resolvingSource = prepared.source();
			try {
				prepare.accept(prepared);
				if (!PhotonOwnedEffectAssets.prepared(prepared.source())) {
					throw new IllegalStateException("组成件未完成静态资产准备");
				}
			} catch (RuntimeException failure) {
				PhotonOwnedEffectAssets.invalidate(prepared.source());
				DEPENDENCY_SOURCES.remove(prepared.source());
				RESOLVED.remove(prepared.source());
				throw failure;
			} finally {
				resolvingSource = previousSource;
			}
		}
	}


	public static FX requireResolvedDefinition(SourceKey source, Identifier id) {
		requireClientThread();
		var definitions = RESOLVED.get(source);
		var definition = definitions == null ? null : definitions.get(id);
		if (definition == null || lookup(source).readiness() != Readiness.READY) {
			throw new IllegalStateException("自有子定义未准备或已失效：" + id);
		}
		return definition;
	}

	public static void registerSnapshotComponents(Identifier effectId, Map<String, Identifier> components) {
		SNAPSHOT_COMPONENTS.putIfAbsent(effectId, Map.copyOf(components));
	}

	public static Map<Identifier, String> dependencySources(SourceKey source) {
		return Map.copyOf(DEPENDENCY_SOURCES.getOrDefault(source, Map.of()));
	}

	/// 应在客户端初始化、首次资源重载之前登记，值为不含 fx/ 和后缀的组件 FX ID。
	public static synchronized void register(Identifier effectId, Map<String, Identifier> components) {
		Objects.requireNonNull(effectId);
		if (components.isEmpty()) {
			throw new IllegalArgumentException("自有特效未登记组件：" + effectId);
		}

		var copy = Map.copyOf(components);
		var previous = REGISTRATIONS.putIfAbsent(effectId, copy);
		if (previous != null && !previous.equals(copy)) {
			throw new IllegalStateException("自有特效重复登记内容冲突：" + effectId);
		}
	}

	private static synchronized boolean registered(Identifier effectId) {
		return REGISTRATIONS.containsKey(effectId);
	}

	private static synchronized Map<Identifier, Map<String, Identifier>> registrations() {
		return Map.copyOf(REGISTRATIONS);
	}

	/// READY 要求组成件定义与静态资产准备均已完成；动态场景纹理仍由实际绘制提供。
	public static Result lookup(SourceKey key) {
		if (!registered(key.effectId())) {
			return new Result(Readiness.UNREGISTERED, null, "");
		}

		if (key.kind() != SourceKind.EXPORTED_FX) {
			var prepared = AUTHORING.get(key);
			if (prepared != null && !PhotonOwnedEffectAssets.deviceCurrent(key)) {
				return new Result(Readiness.PREPARING, null, "设备准备已失效");
			}
			return new Result(prepared == null ? Readiness.PREPARING : Readiness.READY, prepared, "");
		}

		if (preparing) {
			return new Result(Readiness.PREPARING, null, "");
		}

		if (!reloadFailure.isEmpty()) {
			return new Result(Readiness.FAILED, null, reloadFailure);
		}

		var result = exported.get(key.effectId());
		if (result == null) {
			return new Result(Readiness.FAILED, null, "当前资源代次尚未发布该自有特效的数据");
		}

		if (result.prepared() != null && result.prepared().source().revision() != key.revision()) {
			return new Result(Readiness.FAILED, null, "请求的资源代次与已发布数据不一致");
		}

		if (result.prepared() != null && !PhotonOwnedEffectAssets.deviceCurrent(key)) {
			return new Result(Readiness.PREPARING, null, "设备准备已失效");
		}
		return result;
	}

	/// tick 只消费失效通知并派发 CPU 任务；FX 恢复与设备提交使用客户端任务队列。
	public static void refreshDeviceResources() {
		requireClientThread();
		if (PhotonOwnedPreparationScheduler.closed() || preparing
				|| Minecraft.getInstance().getOverlay() instanceof LoadingOverlay) {
			return;
		}

		if (nativeFXGeneration != fullCacheRevision()) {
			nativeFXGeneration = fullCacheRevision();
			PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.EXPORTED, null, ++authoringRevision);
		}
		var currentDevice = PhotonOwnedEffectAssets.deviceIdentity();
		if (observedDeviceIdentity != null && !currentDevice.equals(observedDeviceIdentity)) {
			// 基线随触发同步推进；循环只保留已发布来源，失败任务仍由 Scheduler 自有到期重试。
			observedDeviceIdentity = currentDevice;
			deviceDirty = true;
		}
		if (deviceDirty) {
			deviceDirty = false;
			for (var prepared : AUTHORING.values()) {
				queueDevice(prepared.source());
			}
			for (var prepared : exportedDefinitions.values()) {
				queueDevice(prepared.source());
			}
			queuePrewarm(false);
		}
		if (!QueenBeamResourcePreparation.tick()) {
			queuePrewarm(false);
		}
		dispatchReady(System.nanoTime());
	}

	private static void queueDevice(SourceKey source) {
		PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.DEVICE, source, source.revision());
	}

	private static void dispatchReady(long now) {
		if (dispatchInFlight || !PhotonOwnedPreparationScheduler.hasWork(now)) {
			return;
		}

		for (var kind : PhotonOwnedPreparationScheduler.Kind.values()) {
			var tasks = PhotonOwnedPreparationScheduler.ready(kind, now);
			if (tasks.isEmpty()) {
				continue;
			}

			var task = PhotonOwnedPreparationScheduler.begin(tasks.getFirst());
			if (task.state() != PhotonOwnedPreparationScheduler.State.PREPARING) {
				continue;
			}
			switch (kind) {
				case EXPORTED -> startExported(task);
				case EXPORTED_SOURCE -> startChangedExport(task);
				case QUEEN_BEAM -> startQueen(task);
				case AUTHORING, PUBLISHED_PREVIEW, DEVICE -> startSnapshot(task);
			}
			return;
		}
	}

	private static <T> void dispatch(PhotonOwnedPreparationScheduler.Task task,
	                                 Supplier<T> worker, Consumer<T> commit) {
		dispatchInFlight = true;
		long epoch = DISPATCH_GENERATION.get();
		var device = PhotonOwnedEffectAssets.deviceIdentity();
		var client = Minecraft.getInstance();
		CompletableFuture.supplyAsync(worker).whenComplete((value, failure) ->
				client.schedule(() -> {
					if (epoch != DISPATCH_GENERATION.get()) {
						return;
					}
					dispatchInFlight = false;
					if (!PhotonOwnedPreparationScheduler.current(task, task.revision())) {
						return;
					}
					var pending = pendingSnapshot(task);
					if (pending != null && failure != null) {
						failSnapshot(task, pending, failure);
						return;
					}

					try {
						if (failure != null) {
							throw new IllegalStateException("CPU准备失败", failure);
						}
						if (!device.equals(PhotonOwnedEffectAssets.deviceIdentity())) {
							throw new IllegalStateException("准备期间设备代次已变化");
						}
						if (PhotonOwnedPreparationScheduler.ready(task).state()
								!= PhotonOwnedPreparationScheduler.State.READY_TO_COMMIT) {
							return;
						}
						commit.accept(value);
						PhotonOwnedPreparationScheduler.commit(task);
					} catch (RuntimeException invalid) {
						if (pending != null && invalid instanceof InvalidSnapshotException) {
							failSnapshot(task, pending, invalid);
							return;
						}
						PhotonOwnedPreparationScheduler.fail(task, System.nanoTime() + DEVICE_RETRY_DELAY_NANOS, invalid);
						if (pending != null && !invalid.toString().equals(task.failure())) {
							pending.onRetry().accept(invalid.toString());
						}
					}
				}));
	}

	private static Prepared normalize(Prepared prepared) {
		var components = new LinkedHashMap<String, Component>();
		prepared.components().forEach((name, component) -> components.put(name,
				new Component(component.resource(), component.sourcePack(), component.definition().copy())));
		return new Prepared(prepared.source(), components);
	}

	private static void startExported(PhotonOwnedPreparationScheduler.Task task) {
		var manager = Minecraft.getInstance().getResourceManager();
		dispatch(task, () -> prepare(manager, Profiler.get()), preparations ->
		{
			apply(preparations, manager, Profiler.get());
			if (exportedDataRetry) {
				throw new IllegalStateException("部分导出数据读取失败");
			}
		});
	}

	private static void startQueen(PhotonOwnedPreparationScheduler.Task task) {
		long epoch = DISPATCH_GENERATION.get();
		var client = Minecraft.getInstance();
		QueenBeamResourcePreparation.start(task, () -> epoch == DISPATCH_GENERATION.get()
						&& PhotonOwnedPreparationScheduler.current(task, task.revision()), client::schedule,
				() -> PhotonOwnedPreparationScheduler.fail(task, System.nanoTime() + DEVICE_RETRY_DELAY_NANOS,
				"首轮特效预热未全部完成"));
	}

	private static void queuePrewarm(boolean fullReload) {
		QueenBeamResourcePreparation.queued(System.nanoTime(), fullReload);
		PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.QUEEN_BEAM, null, ++prewarmGeneration);
	}

	private static void startChangedExport(PhotonOwnedPreparationScheduler.Task task) {
		var key = task.source();
		var manager = Minecraft.getInstance().getResourceManager();
		var registered = registrations().get(key.effectId());
		dispatch(task, () -> {
			try {
				return readRegistered(manager, key, registered);
			} catch (IOException failure) {
				throw new UncheckedIOException(failure);
			}
		}, ready -> {
			prepareDefinitions(ready);
			var definitions = new LinkedHashMap<>(exportedDefinitions);
			definitions.put(key.effectId(), ready);
			exportedDefinitions = Map.copyOf(definitions);
			var results = new LinkedHashMap<>(exported);
			results.put(key.effectId(), new Result(Readiness.READY, ready, ""));
			exported = Map.copyOf(results);
		});
	}

	private static void startSnapshot(PhotonOwnedPreparationScheduler.Task task) {
		var source = task.source();
		var pending = pendingSnapshot(task);
		var prepared = pending == null ? null : pending.prepared();
		if (prepared == null) {
			prepared = source.kind() == SourceKind.EXPORTED_FX
					? exportedDefinitions.get(source.effectId()) : AUTHORING.get(source);
		}
		if (prepared == null || !prepared.source().equals(source)) {
			PhotonOwnedPreparationScheduler.cancel(task.id());
			return;
		}

		var snapshot = prepared;
		dispatch(task, () -> normalize(snapshot), ready -> {
			prepareDefinitions(ready);
			if (source.kind() == SourceKind.EXPORTED_FX) {
				var next = new LinkedHashMap<>(exported);
				next.put(source.effectId(), new Result(Readiness.READY, ready, ""));
				exported = Map.copyOf(next);
			} else {
				publishPrepared(ready);
				if (pending != null && PENDING_SNAPSHOTS.remove(source, pending)) {
					pending.completion().complete(source);
				}
			}
		});
	}

	private static @Nullable PendingSnapshot pendingSnapshot(PhotonOwnedPreparationScheduler.Task task) {
		return switch (task.kind()) {
			case AUTHORING, PUBLISHED_PREVIEW -> PENDING_SNAPSHOTS.get(task.source());
			default -> null;
		};
	}

	private static void failSnapshot(PhotonOwnedPreparationScheduler.Task task, PendingSnapshot pending, Throwable failure) {
		PhotonOwnedPreparationScheduler.cancel(task.id());
		if (PENDING_SNAPSHOTS.remove(task.source(), pending)) {
			pending.completion().completeExceptionally(failure);
		}
	}

	private static Result prepareExported(Prepared prepared) {
		try {
			prepareDefinitions(prepared);
			return new Result(Readiness.READY, prepared, "");
		} catch (RuntimeException failure) {
			queueDevice(prepared.source());
			var tasks = PhotonOwnedPreparationScheduler.ready(PhotonOwnedPreparationScheduler.Kind.DEVICE, System.nanoTime());
			for (var task : tasks) {
				if (prepared.source().equals(task.source())) {
					PhotonOwnedPreparationScheduler.fail(task, System.nanoTime() + DEVICE_RETRY_DELAY_NANOS, failure);
				}
			}
			return new Result(Readiness.FAILED, null, "设备资源重建失败：" + failure);
		}
	}

	public static long resourceRevision() {
		return generation;
	}

	/// 编辑器从当前内存工程生成独立组件 NBT；不读取或假定外部文件已保存。
	public static void publishAuthoring(SourceKey key, Map<String, CompoundTag> definitions) {
		requireClientThread();
		if (key.kind() != SourceKind.AUTHORING) {
			throw new IllegalArgumentException("必须使用作者工程来源");
		}

		publishSnapshot(key, definitions);
	}

	public static void publishPublishedPreview(SourceKey key, Map<String, CompoundTag> definitions) {
		requireClientThread();
		if (key.kind() != SourceKind.PUBLISHED_PREVIEW) {
			throw new IllegalArgumentException("必须使用发布预览来源");
		}
		publishSnapshot(key, definitions);
	}

	private static Prepared snapshot(SourceKey key, Map<String, CompoundTag> definitions) {
		var registration = registrations().get(key.effectId());
		if (registration == null || !registration.keySet().equals(definitions.keySet())) {
			registration = SNAPSHOT_COMPONENTS.get(key.effectId());
		}
		if (registration == null || !registration.keySet().equals(definitions.keySet())) {
			throw new IllegalArgumentException("组合组件未登记或不完整：" + key.effectId());
		}

		var components = new LinkedHashMap<String, Component>();
		for (var entry : definitions.entrySet()) {
			components.put(entry.getKey(), new Component(registration.get(entry.getKey()),
					key.kind() == SourceKind.AUTHORING ? "authoring-memory" : "published-preview", entry.getValue()));
		}
		return new Prepared(key, components);
	}

	private static void publishSnapshot(SourceKey key, Map<String, CompoundTag> definitions) {
		var prepared = snapshot(key, definitions);
		prepareDefinitions(prepared);
		publishPrepared(prepared);
	}

	private static void publishPrepared(Prepared prepared) {
		var source = prepared.source();
		var obsolete = AUTHORING.keySet().stream().filter(key -> !key.equals(source) && key.sameOwner(source)).toList();
		AUTHORING.put(source, prepared);
		for (var key : obsolete) {
			AUTHORING.remove(key);
			invalidateDefinition(key);
		}
	}

	public static CompletableFuture<SourceKey> queueSnapshot(SourceKey key, Map<String, CompoundTag> definitions) {
		return queueSnapshot(key, definitions, _ -> {});
	}

	public static CompletableFuture<SourceKey> queueSnapshot(SourceKey key, Map<String, CompoundTag> definitions,
	                                                         Consumer<String> onRetry) {
		if (key.kind() == SourceKind.EXPORTED_FX) {
			return CompletableFuture.failedFuture(new IllegalArgumentException("发行资源由资源管理器加载，快照队列仅接受作者和发布预览"));
		}
		requireClientThread();
		if (PhotonOwnedPreparationScheduler.closed()) {
			throw new IllegalStateException("自有资源准备已关闭");
		}
		Prepared prepared;
		try {
			prepared = snapshot(key, definitions);
		} catch (IllegalArgumentException failure) {
			return CompletableFuture.failedFuture(failure);
		}
		cancelPending(key);
		var completion = new CompletableFuture<SourceKey>();
		PENDING_SNAPSHOTS.put(key, new PendingSnapshot(prepared, completion, onRetry));
		var kind = key.kind() == SourceKind.AUTHORING
				? PhotonOwnedPreparationScheduler.Kind.AUTHORING : PhotonOwnedPreparationScheduler.Kind.PUBLISHED_PREVIEW;
		PhotonOwnedPreparationScheduler.enqueue(kind, key, key.revision());
		return completion;
	}

	public static void cancelPending(SourceKey source) {
		requireClientThread();
		PhotonOwnedPreparationScheduler.cancelSnapshot(source);
		var cancelled = PENDING_SNAPSHOTS.keySet().stream().filter(source::sameOwner).toList();
		for (var key : cancelled) {
			var pending = PENDING_SNAPSHOTS.remove(key);
			pending.completion().cancel(false);
		}
	}

	public static void invalidateAuthoring(Identifier effectId) {
		invalidatePreview(new SourceKey(effectId, SourceKind.AUTHORING, 0));
	}

	public static void invalidatePublishedPreview(Identifier effectId) {
		invalidatePreview(new SourceKey(effectId, SourceKind.PUBLISHED_PREVIEW, 0));
	}

	/// 编辑事件撤销尚未提交的旧修订；工作区稳定后提交新的独占快照。
	public static void markAuthoringDirty(Identifier effectId) {
		cancelPending(new SourceKey(effectId, SourceKind.AUTHORING, 0));
	}

	public static void markPublishedPreviewDirty(Identifier effectId) {
		cancelPending(new SourceKey(effectId, SourceKind.PUBLISHED_PREVIEW, 0));
	}

	/// 通知可能来自渲染回调；只置位，来源枚举在客户端消费通知时执行。
	public static void markDeviceDirty() {
		deviceDirty = true;
	}

	public static int fullCacheRevision() {
		return FULL_CACHE_REVISION.get();
	}

	public static void cacheCleared() {
		FULL_CACHE_REVISION.incrementAndGet();
	}

	public static void resourcesChanged(Collection<Identifier> locations) {
		var changed = Set.copyOf(locations);
		Minecraft.getInstance().execute(() -> {
			if (PhotonOwnedPreparationScheduler.closed()) {
				return;
			}
			registrations().forEach((id, components) -> {
				var source = new SourceKey(id, SourceKind.EXPORTED_FX, generation);
				if (!Collections.disjoint(components.values(), changed) || dependsOn(source, changed)) {
					PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.EXPORTED_SOURCE, source, generation);
				}
			});
			AUTHORING.keySet().stream().filter(source -> dependsOn(source, changed)).forEach(PhotonOwnedEffectResources::queueDevice);
			if (QueenBeamResourcePreparation.invalidate(changed)) {
				queuePrewarm(false);
			}
		});
	}

	private static boolean dependsOn(SourceKey source, Set<Identifier> changed) {
		return !Collections.disjoint(DEPENDENCY_SOURCES.getOrDefault(source, Map.of()).keySet(), changed);
	}

	private static void invalidateDefinition(SourceKey key) {
		var invalidate = DEFINITION_INVALIDATORS.get(key.effectId());
		if (invalidate != null) {
			invalidate.accept(key);
		}
		PhotonOwnedEffectAssets.invalidate(key);
		DEPENDENCY_SOURCES.remove(key);
		RESOLVED.remove(key);
	}

	public static void invalidatePreview(SourceKey source) {
		cancelPending(source);
		PhotonOwnedPreparationScheduler.cancelSource(source);
		for (var key : AUTHORING.keySet().stream().filter(source::sameOwner).toList()) {
			AUTHORING.remove(key);
			invalidateDefinition(key);
		}
	}

	/// 全局定义不依赖世界；仅客户端退出时撤销全部准备任务与回调。
	public static void closePreparation() {
		requireClientThread();
		DISPATCH_GENERATION.incrementAndGet();
		dispatchInFlight = false;
		observedDeviceIdentity = null;
		PhotonOwnedPreparationScheduler.close();
		QueenBeamResourcePreparation.cancel();
		var pending = List.copyOf(PENDING_SNAPSHOTS.values());
		PENDING_SNAPSHOTS.clear();
		pending.forEach(snapshot -> snapshot.completion().cancel(false));
		for (var source : List.copyOf(AUTHORING.keySet())) {
			invalidateDefinition(source);
		}
		AUTHORING.clear();
	}

	private static void requireClientThread() {
		if (!Minecraft.getInstance().isSameThread()) {
			throw new IllegalStateException("自有特效资源必须在客户端线程发布");
		}
	}

	private static Map<Identifier, Result> prepare(ResourceManager manager, ProfilerFiller profiler) {
		var results = new LinkedHashMap<Identifier, Result>();
		for (var entry : registrations().entrySet()) {
			try {
				var source = new SourceKey(entry.getKey(), SourceKind.EXPORTED_FX, 0);
				results.put(entry.getKey(), new Result(Readiness.READY, readRegistered(manager, source, entry.getValue()), ""));
			} catch (IOException | RuntimeException exception) {
				results.put(entry.getKey(), new Result(Readiness.FAILED, null, "自有特效组件数据准备失败：" + exception));
			}
		}

		return Map.copyOf(results);
	}

	private static Component readComponent(ResourceManager manager, Identifier effectId) throws IOException {
		var nativePath = Identifier.fromNamespaceAndPath(effectId.getNamespace(), "fx/" + effectId.getPath() + ".fx");
		var selected = manager.getResource(nativePath);
		var actualPath = nativePath;

		var resource = selected.orElseThrow(() -> new IOException("缺少自有特效资源：" + effectId));
		try (var stream = new BufferedInputStream(resource.open())) {
			var document = PhotonResourceReader.read(actualPath.toString(),
					PhotonResourceDocument.Kind.of(actualPath.getPath()), stream, PhotonResourceLimits.DEFAULT);
			return new Component(actualPath, resource.sourcePackId(),
					Objects.requireNonNull(document.nbt()));
		}
	}

	private static Prepared readRegistered(ResourceManager manager, SourceKey source, Map<String, Identifier> registration) throws IOException {
		var components = new LinkedHashMap<String, Component>();
		for (var component : registration.entrySet()) {
			components.put(component.getKey(), readComponent(manager, component.getValue()));
		}
		return normalize(new Prepared(source, components));
	}

	private static void apply(Map<Identifier, Result> preparations, ResourceManager manager, ProfilerFiller profiler) {
		requireClientThread();
		// 发布时重新采样设备凭据；准备期间若已变化，下一次 tick 会再次入队。
		var appliedDevice = PhotonOwnedEffectAssets.deviceIdentity();
		exportedDataRetry = false;
		long nextGeneration = generation + 1;
		var previousDefinitions = exportedDefinitions;
		var definitions = new LinkedHashMap<Identifier, Prepared>();
		var published = new LinkedHashMap<Identifier, Result>();
		preparations.forEach((id, result) -> {
			var prepared = result.prepared();
			if (prepared == null) {
				exportedDataRetry = true;
				prepared = previousDefinitions.get(id);
				if (prepared == null) {
					published.put(id, result);
					return;
				}
			}
			var ready = new Prepared(new SourceKey(id, SourceKind.EXPORTED_FX, nextGeneration), prepared.components());
			var preparation = prepareExported(ready);
			var previous = previousDefinitions.get(id);
			if (preparation.readiness() != Readiness.READY && previous != null) {
				var fallback = new Prepared(ready.source(), previous.components());
				var restored = prepareExported(fallback);
				if (restored.readiness() == Readiness.READY) {
					ready = fallback;
					preparation = restored;
					exportedDataRetry = true;
				}
			}
			definitions.put(id, ready);
			published.put(id, preparation);
		});
		exportedDefinitions = Map.copyOf(definitions);
		exported = Map.copyOf(published);
		generation = nextGeneration;
		reloadFailure = "";
		nativeFXGeneration = fullCacheRevision();
		observedDeviceIdentity = appliedDevice;
		for (var prepared : previousDefinitions.values()) {
			PhotonOwnedPreparationScheduler.cancelSource(prepared.source().effectId(), SourceKind.EXPORTED_FX);
			invalidateDefinition(prepared.source());
		}
		// 导出替换不撤销作者任务；导出失败的设备任务须保留自己的到期时间。
		for (var entry : published.entrySet()) {
			if (entry.getValue().readiness() == Readiness.FAILED && definitions.containsKey(entry.getKey())) {
				var source = definitions.get(entry.getKey()).source();
				var task = PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.DEVICE, source, source.revision());
				PhotonOwnedPreparationScheduler.fail(task, System.nanoTime() + DEVICE_RETRY_DELAY_NANOS, entry.getValue().failure());
			}
		}
		preparing = false;
		queuePrewarm(true);
	}

	private static synchronized long beginReload() {
		long epoch = DISPATCH_GENERATION.incrementAndGet();
		dispatchInFlight = false;
		observedDeviceIdentity = null;
		preparing = true;
		reloadFailure = "";
		return epoch;
	}

	private static synchronized void finishReload(long epoch, @Nullable Throwable failure) {
		if (epoch != DISPATCH_GENERATION.get()) {
			return;
		}
		if (failure != null) {
			reloadFailure = "自有特效资源重载失败：" + failure;
			PhotonOwnedPreparationScheduler.resumeAfterReload(false);
		}
		preparing = false;
	}

	@Override
	public CompletableFuture<Void> reload(SharedState currentReload, Executor taskExecutor,
	                                      PreparationBarrier barrier, Executor reloadExecutor) {
		long epoch = beginReload();
		try {
			return CompletableFuture.supplyAsync(() -> prepare(currentReload.resourceManager(), Profiler.get()), taskExecutor)
					.thenCompose(barrier::wait)
					.thenAcceptAsync(preparations -> {
						if (epoch != DISPATCH_GENERATION.get() || PhotonOwnedPreparationScheduler.closed()) {
							return;
						}
						PhotonOwnedPreparationScheduler.resumeAfterReload(true);
						apply(preparations, currentReload.resourceManager(), Profiler.get());
						if (exportedDataRetry) {
							var task = PhotonOwnedPreparationScheduler.enqueue(PhotonOwnedPreparationScheduler.Kind.EXPORTED, null, epoch);
							PhotonOwnedPreparationScheduler.fail(task, System.nanoTime() + DEVICE_RETRY_DELAY_NANOS, "资源读取失败");
						}
					}, reloadExecutor)
					.whenComplete((_, failure) -> finishReload(epoch, failure));
		} catch (RuntimeException exception) {
			finishReload(epoch, exception);
			throw exception;
		}
	}

	public enum SourceKind {AUTHORING, EXPORTED_FX, PUBLISHED_PREVIEW}

	public enum Readiness {UNREGISTERED, PREPARING, READY, FAILED}

	public static class InvalidSnapshotException extends IllegalArgumentException {
		public InvalidSnapshotException(String message) {
			super(message);
		}

		public InvalidSnapshotException(String message, RuntimeException cause) {
			super(message, cause);
		}
	}

	private static final class PendingSnapshot {
		private final Prepared prepared;
		private final CompletableFuture<SourceKey> completion;
		private final Consumer<String> onRetry;

		private PendingSnapshot(Prepared prepared, CompletableFuture<SourceKey> completion, Consumer<String> onRetry) {
			this.prepared = prepared;
			this.completion = completion;
			this.onRetry = onRetry;
		}

		private Prepared prepared() { return prepared; }
		private CompletableFuture<SourceKey> completion() { return completion; }
		private Consumer<String> onRetry() { return onRetry; }
	}

	public static final class SourceKey {
		private final Identifier effectId;
		private final SourceKind kind;
		private final long revision;
		private final @Nullable UUID workspace;

		public SourceKey(Identifier effectId, SourceKind kind, long revision) {
			this(effectId, kind, revision, null);
		}

		public SourceKey(Identifier effectId, SourceKind kind, long revision, @Nullable UUID workspace) {
			this.effectId = Objects.requireNonNull(effectId);
			this.kind = Objects.requireNonNull(kind);
			this.revision = revision;
			this.workspace = workspace;
		}

		public Identifier effectId() { return effectId; }
		public SourceKind kind() { return kind; }
		public long revision() { return revision; }
		public @Nullable UUID workspace() { return workspace; }

		@Override
		public boolean equals(Object other) {
			return other instanceof SourceKey key && sameOwner(key) && revision == key.revision;
		}

		@Override
		public int hashCode() {
			return Objects.hash(effectId, kind, revision, workspace);
		}

		@Override
		public String toString() {
			return "SourceKey[effectId=" + effectId + ", kind=" + kind + ", revision=" + revision + ", workspace=" + workspace + "]";
		}

		public boolean sameOwner(SourceKey other) {
			return kind == other.kind && effectId.equals(other.effectId) && Objects.equals(workspace, other.workspace);
		}

		public SourceKey atRevision(long value) {
			return new SourceKey(effectId, kind, value, workspace);
		}
	}

	/// 每个组件保存序列化定义的独占副本；访问时再次复制，禁止修改发布成果。
	public static class Component {
		private final Identifier resource;
		private final String sourcePack;
		private final CompoundTag definition;

		private Component(Identifier resource, String sourcePack, CompoundTag definition) {
			this.resource = resource;
			this.sourcePack = sourcePack;
			this.definition = definition.copy();
		}

		public Identifier resource() {
			return resource;
		}

		public String sourcePack() {
			return sourcePack;
		}

		public CompoundTag definition() {
			return definition.copy();
		}
	}

	public static final class Prepared {
		private final SourceKey source;
		private final Map<String, Component> components;

		public Prepared(SourceKey source, Map<String, Component> components) {
			this.source = Objects.requireNonNull(source);
			this.components = Map.copyOf(components);
		}

		public SourceKey source() { return source; }
		public Map<String, Component> components() { return components; }
	}

	public static final class Result {
		private final Readiness readiness;
		private final @Nullable Prepared prepared;
		private final String failure;

		public Result(Readiness readiness, @Nullable Prepared prepared, String failure) {
			this.readiness = Objects.requireNonNull(readiness);
			this.failure = Objects.requireNonNull(failure);
			if ((readiness == Readiness.READY) == (prepared == null)) {
				throw new IllegalArgumentException("仅数据就绪状态允许且必须提供准备成果");
			}
			this.prepared = prepared;
		}

		public Readiness readiness() { return readiness; }
		public @Nullable Prepared prepared() { return prepared; }
		public String failure() { return failure; }
	}
}
