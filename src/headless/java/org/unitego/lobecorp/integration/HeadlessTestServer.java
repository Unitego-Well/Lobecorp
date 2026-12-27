package org.unitego.lobecorp.integration;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.yggdrasil.ServicesKeySet;
import net.minecraft.SystemReport;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gizmos.GizmoCollector;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggingLevelLoadListener;
import net.minecraft.server.notifications.EmptyNotificationService;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.debugchart.LocalSampleLogger;
import net.minecraft.util.debugchart.SampleLogger;
import net.minecraft.util.worldupdate.UpgradeProgress;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.CommonHooks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.resource.ResourcePackLoader;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class HeadlessTestServer extends MinecraftServer {
	private final SampleLogger sampleLogger = new LocalSampleLogger(4);
	private final HashMap<UUID, FakePlayer> testPlayers = new HashMap<>();
	private boolean lifecycleEntered;
	private boolean closed;

	private HeadlessTestServer(LevelStorageSource.LevelStorageAccess storage, PackRepository packs, WorldStem stem) {
		super(Thread.currentThread(), storage, packs, stem, Optional.empty(), Proxy.NO_PROXY, DataFixers.getDataFixer(),
				new Services(null, ServicesKeySet.EMPTY, null, null, null), LoggingLevelLoadListener.forDedicatedServer(), false);
	}

	/// 只打开调用者指定的现有开发世界。路径错误或数据缺失时不创建测试世界。
	public static HeadlessTestServer startExisting(Path world) throws Exception {
		var existing = world.toRealPath();
		if (!Files.isRegularFile(existing.resolve("level.dat"))) {
			throw new IOException("Missing level.dat in development world");
		}
		return start(existing.getParent(), existing.getFileName().toString(), () -> {});
	}

	public static HeadlessTestServer start(Path directory) throws Exception {
		return start(directory, () -> {});
	}

	static HeadlessTestServer start(Path directory, Runnable backgroundStarted) throws Exception {
		return start(directory, "test-world", backgroundStarted);
	}

	private static HeadlessTestServer start(Path directory, String name, Runnable backgroundStarted) throws Exception {
		if (Boolean.getBoolean("lobecorp.test.codeOnly")) {
			throw new IllegalStateException("纯代码测试禁止启动游戏，请为该用例添加 headless-game 标签");
		}

		var storage = LevelStorageSource.createDefault(directory).validateAndCreateAccess(name);
		var background = Executors.newVirtualThreadPerTaskExecutor();
		var firstTask = new AtomicBoolean(true);
		Executor loadingExecutor = task -> background.execute(() -> {
			if (firstTask.getAndSet(false)) {
				backgroundStarted.run();
			}
			task.run();
		});
		HeadlessTestServer server = null;
		TestPackRepository packs = null;
		WorldStem stem = null;
		try {
			var saved = storage.hasWorldData() ? DataFixers.getFileFixer().fix(storage,
					storage.getUnfixedDataTagWithFallback(), new UpgradeProgress()) : null;
			packs = new TestPackRepository(storage);
			packs.reload();
			var enabled = new ArrayList<>(packs.getAvailableIds());
			enabled.remove("vanilla");
			enabled.addFirst("vanilla");
			var settings = new WorldDataConfiguration(new DataPackConfig(enabled, List.of()), FeatureFlags.DEFAULT_FLAGS);
			var packConfig = new WorldLoader.PackConfig(packs, settings, false, true);
			var init = new WorldLoader.InitConfig(packConfig, Commands.CommandSelection.DEDICATED, LevelBasedPermissionSet.OWNER);
			var loading = Util.<WorldStem>blockUntilDone(executor ->
				WorldLoader.load(init, context -> {
					if (saved != null) {
						var data = LevelStorageSource.getLevelDataAndDimensions(storage, saved, context.dataConfiguration(),
								context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM), context.datapackWorldgen());
						return new WorldLoader.DataLoadOutput<>(data.worldDataAndGenSettings(), data.dimensions().dimensionsRegistryAccess());
					}
					var dimensions = context.datapackWorldgen().lookupOrThrow(Registries.WORLD_PRESET)
							.getOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
					var complete = dimensions.bake(context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM));
					var levelSettings = new LevelSettings("Headless integration", GameType.CREATIVE,
							LevelSettings.DifficultySettings.DEFAULT, true, context.dataConfiguration());
					var levelData = new PrimaryLevelData(levelSettings, complete.specialWorldProperty(), complete.lifecycle());
					return new WorldLoader.DataLoadOutput<>(
							new LevelDataAndDimensions.WorldDataAndGenSettings(levelData,
									new WorldGenSettings(new WorldOptions(0L, false, false), dimensions)),
							complete.dimensionsRegistryAccess());
				}, WorldStem::new, loadingExecutor, executor));
			if (loading.state() == Future.State.SUCCESS) {
				stem = loading.resultNow();
			}
			if (!loading.isDone() || Thread.currentThread().isInterrupted()) {
				loading.cancel(true);
				throw new InterruptedException("Headless server datapack loading interrupted");
			}
			stem = loading.get();
			background.shutdown();
			if (!awaitLoadingTasks(background)) {
				throw new IllegalStateException("Headless server datapack tasks did not stop after loading");
			}
			if (Thread.currentThread().isInterrupted()) {
				throw new InterruptedException("Headless server datapack shutdown interrupted");
			}
			server = new HeadlessTestServer(storage, packs, stem);
			server.initServer();
			ServerLifecycleHooks.handleServerStarted(server);
			return server;
		} catch (Exception | Error failure) {
			boolean interrupted = failure instanceof InterruptedException || failure instanceof CancellationException
					|| Thread.currentThread().isInterrupted();
			Thread.interrupted();
			try {
				background.shutdownNow();
				if (server == null) {
					boolean stopped = awaitLoadingTasks(background);
					interrupted |= Thread.interrupted();
					if (stopped) {
						closeFailedLoad(stem, packs, storage);
					} else {
						failure.addSuppressed(new IllegalStateException("Headless server datapack tasks are still stopping"));
						closeWhenLoadingStops(background, stem, packs, storage);
					}
				} else {
					server.close();
				}
			} catch (Exception | Error cleanup) {
				failure.addSuppressed(cleanup);
			} finally {
				if (interrupted) {
					Thread.currentThread().interrupt();
				}
			}
			throw failure;
		}
	}

	private static boolean awaitLoadingTasks(ExecutorService background) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		boolean interrupted = false;
		try {
			while (!background.isTerminated()) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					return false;
				}
				try {
					return background.awaitTermination(remaining, TimeUnit.NANOSECONDS);
				} catch (InterruptedException ignored) {
					interrupted = true;
				}
			}
			return true;
		} finally {
			if (interrupted) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private static void closeFailedLoad(WorldStem stem, TestPackRepository packs,
	                                    LevelStorageSource.LevelStorageAccess storage) throws IOException {
		try (storage) {
			if (stem != null) {
				stem.close();
			} else if (packs != null) {
				packs.closeOpenedPacks();
			}
		}
	}

	private static void closeWhenLoadingStops(ExecutorService background, WorldStem stem, TestPackRepository packs,
	                                          LevelStorageSource.LevelStorageAccess storage) {
		Thread.startVirtualThread(() -> {
			background.close();
			try {
				closeFailedLoad(stem, packs, storage);
			} catch (IOException failure) {
				throw new UncheckedIOException(failure);
			}
		});
	}

	private static final class TestPackRepository extends PackRepository {
		private List<PackResources> opened = List.of();
		private boolean closed;

		private TestPackRepository(LevelStorageSource.LevelStorageAccess storage) {
			super(new ServerPacksSource(storage.parent().getWorldDirValidator()),
					new FolderRepositorySource(storage.getLevelPath(LevelResource.DATAPACK_DIR),
							PackType.SERVER_DATA, PackSource.WORLD, storage.parent().getWorldDirValidator()));
			ResourcePackLoader.populatePackRepository(this, PackType.SERVER_DATA, false);
		}

		@Override
		public synchronized List<PackResources> openAllSelected() {
			if (closed) {
				throw new CancellationException("Headless server datapack loading closed");
			}
			opened = super.openAllSelected();
			return opened;
		}

		private synchronized void closeOpenedPacks() {
			closed = true;
			opened.forEach(PackResources::close);
		}
	}

	@Override
	protected boolean initServer() {
		setMotd("Headless integration");
		setPlayerList(new PlayerList(this, registries(), playerDataStorage, new EmptyNotificationService()) {
			@Override
			public ServerPlayer getPlayer(UUID playerId) {
				return testPlayers.get(playerId);
			}
		});
		lifecycleEntered = true;
		ServerLifecycleHooks.handleServerAboutToStart(this);
		loadLevel();
		overworld().getGameRules().set(GameRules.SPAWN_MOBS, false, this);
		overworld().getGameRules().set(GameRules.ADVANCE_WEATHER, false, this);
		ServerLifecycleHooks.handleServerStarting(this);
		return true;
	}

	public FakePlayer createPlayer(String name) {
		return createPlayer(new GameProfile(UUID.randomUUID(), name));
	}

	public FakePlayer createPlayer(GameProfile profile) {
		var player = new FakePlayer(overworld(), profile);
		testPlayers.put(player.getUUID(), player);
		return player;
	}

	public FakePlayer createPlayer(String name, RandomSource controlledRandom) {
		var player = new FakePlayer(overworld(), new GameProfile(UUID.randomUUID(), name)) {
			@Override
			public RandomSource getRandom() {
				return controlledRandom;
			}
		};
		testPlayers.put(player.getUUID(), player);
		return player;
	}

	public FakePlayer createDamageablePlayer(String name) {
		var player = new FakePlayer(overworld(), new GameProfile(UUID.randomUUID(), name)) {
			@Override
			public void die(DamageSource source) {
				CommonHooks.onLivingDeath(this, source);
			}
		};
		testPlayers.put(player.getUUID(), player);
		player.setGameMode(GameType.SURVIVAL);
		player.setInvulnerable(false);
		player.connection.markClientLoaded();
		return player;
	}

	public void tick(int ticks) {
		try (var ignored = Gizmos.withCollector(GizmoCollector.NOOP)) {
			for (int step = 0; step < ticks; step++) {
				runAllTasks();
				for (var level : getAllLevels()) {
					while (level.getChunkSource().pollTask()) {
						Thread.onSpinWait();
					}
				}
				tickServer(() -> true);
			}
		}
	}

	public void loadTickingChunk(BlockPos position) {
		loadTickingChunk(overworld(), position);
	}

	public void loadTickingChunk(ServerLevel level, BlockPos position) {
		if (level.getServer() != this) throw new IllegalArgumentException("Different test server");
		var chunk = ChunkPos.containing(position);
		level.setChunkForced(chunk.x(), chunk.z(), true);
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
		while (!level.isPositionEntityTicking(position) || !level.areEntitiesActuallyLoadedAndTicking(chunk)) {
			if (System.nanoTime() >= deadline) {
				throw new IllegalStateException("Test chunk did not become entity-ticking: " + chunk);
			}
			tick(1);
			Thread.yield();
		}
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		try {
			if (lifecycleEntered) {
				ServerLifecycleHooks.handleServerStopping(this);
			}
		} finally {
			try {
				super.close();
			} finally {
				if (lifecycleEntered) {
					ServerLifecycleHooks.handleServerStopped(this);
				}
			}
		}
	}

	@Override
	public LevelBasedPermissionSet operatorUserPermissions() {
		return LevelBasedPermissionSet.OWNER;
	}

	@Override
	public PermissionSet getFunctionCompilationPermissions() {
		return LevelBasedPermissionSet.OWNER;
	}

	@Override
	public boolean shouldRconBroadcast() {
		return false;
	}

	@Override
	protected SampleLogger getTickTimeLogger() {
		return sampleLogger;
	}

	@Override
	public boolean isTickTimeLoggingEnabled() {
		return false;
	}

	@Override
	public SystemReport fillServerSystemReport(SystemReport report) {
		return report;
	}

	@Override
	public boolean isDedicatedServer() {
		return true;
	}

	@Override
	public int getRateLimitPacketsPerSecond() {
		return 0;
	}

	@Override
	public boolean useNativeTransport() {
		return false;
	}

	@Override
	public boolean isPublished() {
		return false;
	}

	@Override
	public boolean shouldInformAdmins() {
		return false;
	}

	@Override
	public boolean isSingleplayerOwner(NameAndId player) {
		return false;
	}

	@Override
	public int getMaxPlayers() {
		return 8;
	}
}
