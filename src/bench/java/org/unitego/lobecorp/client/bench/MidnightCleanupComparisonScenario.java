package org.unitego.lobecorp.client.bench;

import com.zhongbai233.bench.api.neoforge.client.BenchCaptureOptions;
import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;
import com.zhongbai233.bench.api.neoforge.client.BenchClientPose;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenario;
import com.zhongbai233.bench.api.neoforge.client.BenchClientStepResult;
import com.zhongbai233.bench.api.neoforge.client.BenchPoseHold;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.unitego.lobecorp.api.encounter.Encounters;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupAtmosphere;
import org.unitego.lobecorp.client.horde.HordeClient;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;
import org.unitego.lobecorp.world.horde.HordeSavedData;
import org.unitego.lobecorp.world.horde.HordeStartRequest;
import org.unitego.lobecorp.world.horde.HordeStopMode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/// 正式模板自然结束后，用本轮峰值数量的真实清道夫做对照。帧间隔与服务端实际耗时独立采集。
@SuppressWarnings("resource")
public class MidnightCleanupComparisonScenario implements BenchClientScenario {
	public static final String ID = "lobecorp.midnight-cleanup-comparison";
	private static final int CONTROL_TICKS = 300;
	private final Consumer<RenderFrameEvent.Post> frameListener = this::frame;
	private final Consumer<ServerTickEvent.Post> tickListener = this::tick;
	private final StringBuilder frames = new StringBuilder("tick,phase,members,ns\n");
	private final StringBuilder ticks = new StringBuilder("tick,phase,members,ns\n");
	private final Map<String, CompletableFuture<Path>> pictures = new LinkedHashMap<>();
	private final List<Mob> targets = new ArrayList<>();
	private final List<Mob> controls = new ArrayList<>();
	private final UUID firstOpening = UUID.randomUUID();
	private final UUID secondOpening = UUID.randomUUID();
	private final HordeEncounterSpark spark = new HordeEncounterSpark();
	private ServerLevel level;
	private Vec3 center;
	private UUID eventId;
	private int startTick;
	private int arrival;
	private int localEnd;
	private int removedAt = -1;
	private int peak;
	private int controlCount;
	private volatile String phase = "setup";
	private volatile int elapsed;
	private volatile int members;
	private long previousFrame;
	private BenchClientPose originalPose;
	private BenchPoseHold pose;
	private Difficulty originalDifficulty;
	private boolean originalSpawning;
	private boolean originalTime;
	private boolean sparkOwned;
	private boolean sparkStopping;
	private long overlapBegan = -1;
	private long removedOpenings = -1;
	private boolean removalVerified;

	private static void row(StringBuilder output, int tick, String phase, int members, long nanos) {
		output.append(tick).append(',').append(phase).append(',').append(members).append(',').append(nanos).append('\n');
	}

	private static void removeOpening(UUID id) {
		var packet = new CompoundTag();
		packet.putString("id", id.toString());
		packet.putString("kind", "remove");
		HordeClient.apply(packet);
	}

	@Override
	public void setup(BenchClientContext context) throws Exception {
		var server = context.minecraft().getSingleplayerServer();
		if (server == null) {
			throw new IllegalStateException("需要独立的集成测试世界");
		}

		double y = context.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
		center = new Vec3(0.5, y, 0.5);
		originalPose = context.automation().pose();
		pose = context.automation().holdPose(BenchClientPose.lookingAt(center.x, y + 4, center.z - 18,
				center.x, y + 1, center.z + 3));
		var dimension = context.level().dimension();
		server.submit(() -> {
			level = Objects.requireNonNull(server.getLevel(dimension), "测试维度未加载");
			originalDifficulty = level.getDifficulty();
			originalSpawning = level.getGameRules().get(GameRules.SPAWN_MOBS);
			originalTime = level.getGameRules().get(GameRules.ADVANCE_TIME);
			server.setDifficulty(Difficulty.NORMAL, true);
			level.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
			level.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
			for (int i = 0; i < 4; i++) {
				var target = Objects.requireNonNull(EntityType.COW.create(level, EntitySpawnReason.COMMAND), "测试目标创建失败");
				int row = i / 2;
				target.setNoAi(true);
				target.setInvulnerable(true);
				target.setPersistenceRequired();
				target.setPos(center.add((i % 2) * 12 - 6, 0, row * 12 - 5));
				if (!level.addFreshEntity(target)) {
					throw new IllegalStateException("测试目标未加入世界");
				}

				targets.add(target);
			}

			double length = MidnightCleanupEncounter.TEMPLATE_LENGTH;
			var profile = Objects.requireNonNull(Hordes.profile(MidnightCleanupEncounter.ID), "深夜清扫模板未注册");
			double speed = profile.movementSpeed();
			int duration = MidnightCleanupEncounter.TEMPLATE_TICKS - (int) Math.ceil(length / speed);
			var from = center.add(-length * 0.5, 0, 0);
			var to = center.add(length * 0.5, 0, 0);
			var result = Encounters.start(level, MidnightCleanupEncounter.ID,
					new HordeStartRequest(from, to, List.of(), duration, MidnightCleanupEncounter.TEMPLATE_WIDTH));
			if (!result.started()) {
				throw new IllegalStateException(result.message());
			}

			eventId = result.eventId();
			startTick = server.getTickCount();
			arrival = (int) Math.ceil(length * 0.5 / speed);
			localEnd = duration + arrival;
		}).join();
		NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Post.class, frameListener);
		NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, tickListener);
		spark.start(context);
		sparkOwned = true;
	}

	private void frame(RenderFrameEvent.Post event) {
		long now = System.nanoTime();
		if (previousFrame != 0) {
			row(frames, elapsed, phase, members, now - previousFrame);
		}

		previousFrame = now;
	}

	private void tick(ServerTickEvent.Post event) {
		var server = event.getServer();
		if (server != level.getServer()) {
			return;
		}

		int now = server.getTickCount();
		// Post 在本刻耗时写入原版环形缓冲之前触发，读上一刻已结算的槽，同时使用上一刻的阶段。
		var times = server.getTickTimesNanos();
		if (elapsed > 0) {
			row(ticks, elapsed, phase, members, times[Math.floorMod(now - 1, times.length)]);
		}

		elapsed = now - startTick;
		var data = HordeSavedData.get(server);
		var encounter = data.events().get(eventId);
		if (encounter != null) {
			members = data.memberEvents().size();
			peak = Math.max(peak, members);
			long time = encounter.tick();
			if (time < arrival - MidnightCleanupEncounter.OPENING_WARNING_TICKS) {
				phase = "approach";
			} else if (time < arrival) {
				phase = "opening";
			} else if (time < localEnd - MidnightCleanupEncounter.SPAWN_CUTOFF_TICKS) {
				phase = "wave";
			} else {
				phase = "closing";
			}
			return;
		}

		if (removedAt < 0) {
			removedAt = now;
		}

		int after = now - removedAt;
		if (after < 80) {
			phase = "exit";
			members = 0;
			return;
		}

		if (after == 80) {
			controlCount = Integer.getInteger("lobecorp.bench.midnightControlCount", peak);
			for (int i = 0; i < controlCount; i++) {
				var mob = Objects.requireNonNull(OrdealEntityTypes.SWEEPER.get().create(level, EntitySpawnReason.COMMAND),
						"对照清道夫创建失败");
				int row = i / 6;
				mob.setPos(center.add((i % 6) * 2 - 5, 0, row * 2));
				mob.setPersistenceRequired();
				mob.setTarget(targets.get(i % targets.size()));
				level.addFreshEntity(mob);
				controls.add(mob);
			}
		}

		members = (int) controls.stream().filter(Mob::isAlive).count();
		phase = after < 140 ? "controlWarmup" : after < 140 + CONTROL_TICKS ? "control" : "done";
	}

	@Override
	public BenchClientStepResult measure(BenchClientContext context) throws Exception {
		String current = phase;
		if ((current.equals("opening") && elapsed >= arrival - 145 || current.equals("wave") && members > 0
				|| current.equals("closing") && elapsed >= localEnd - 45 || current.equals("control"))
				&& !pictures.containsKey(current)) {
			pictures.put(current, context.automation().captureScreenshot("midnight-" + current,
					BenchCaptureOptions.defaults().withHiddenHud(false)));
		}

		if (!current.equals("done")) {
			return BenchClientStepResult.CONTINUE;
		}

		if (!sparkStopping) {
			spark.stop(context);
			sparkStopping = true;
		}

		return spark.capture(context) && verifyOverlappingOpenings(context)
				? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
	}

	/// 主段性能采样与本地 profile 已结束，此处只验证真实客户端的叠加入场与 remove 接收路径。
	private boolean verifyOverlappingOpenings(BenchClientContext context) {
		long now = context.level().getGameTime();
		if (overlapBegan < 0) {
			if (MidnightCleanupAtmosphere.sky(0) != null) {
				throw new AssertionError("自然退场后天幕仍存在");
			}

			overlapBegan = now;
			MidnightCleanupAtmosphere.start(firstOpening, 0);
			return false;
		}

		if (now - overlapBegan < 12) {
			return false;
		}

		if (removedOpenings < 0) {
			var before = MidnightCleanupAtmosphere.sky(0);
			MidnightCleanupAtmosphere.start(secondOpening, 90);
			var after = MidnightCleanupAtmosphere.sky(0.25F);
			if (before == null || after == null || before.direction().dot(after.direction()) < 0.999) {
				throw new AssertionError("第二个入场包重置了仍然可见的天幕方向");
			}

			removeOpening(firstOpening);
			removeOpening(secondOpening);
			removedOpenings = now;
			return false;
		}

		if (now - removedOpenings < MidnightCleanupEncounter.ATMOSPHERE_LEAVE_TICKS + 6) {
			return false;
		}

		if (MidnightCleanupAtmosphere.sky(0) != null) {
			throw new AssertionError("未就绪事件被移除后仍参与天幕选择");
		}

		removalVerified = true;
		return true;
	}

	@Override
	public void verify(BenchClientContext context) throws Exception {
		long syncedControls = controls.stream().filter(mob -> context.level().getEntity(mob.getId()) != null).count();
		if (peak < 1 || members != controlCount || syncedControls != controlCount || removedAt < 0
				|| pictures.size() != 4 || !removalVerified) {
			throw new AssertionError("遭遇与对照负载不完整 peak=" + peak + " control=" + controlCount + " synced=" + syncedControls
					+ " captures=" + pictures.keySet());
		}

		for (var picture : pictures.values()) {
			if (!Files.isRegularFile(picture.join())) {
				throw new AssertionError("阶段截图缺失");
			}
		}
	}

	@Override
	public void teardown(BenchClientContext context) throws Exception {
		if (overlapBegan >= 0 && removedOpenings < 0) {
			removeOpening(firstOpening);
			removeOpening(secondOpening);
		}

		NeoForge.EVENT_BUS.unregister(frameListener);
		NeoForge.EVENT_BUS.unregister(tickListener);
		if (sparkOwned && !sparkStopping) {
			spark.stop(context);
		}

		if (level != null) {
			level.getServer().submit(() -> {
				if (eventId != null && HordeSavedData.get(level.getServer()).events().containsKey(eventId)) {
					Encounters.stop(level.getServer(), eventId, HordeStopMode.CLEAR);
				}
				controls.forEach(Mob::discard);
				targets.forEach(Mob::discard);
				level.getGameRules().set(GameRules.SPAWN_MOBS, originalSpawning, level.getServer());
				level.getGameRules().set(GameRules.ADVANCE_TIME, originalTime, level.getServer());
				level.getServer().setDifficulty(originalDifficulty, true);
			}).join();
		}

		if (pose != null) {
			pose.close();
			context.automation().setPose(originalPose);
		}
		var dir = context.resultDirectory().resolve("artifacts/midnight-comparison");
		Files.createDirectories(dir);
		Files.writeString(dir.resolve("frames.csv"), frames);
		Files.writeString(dir.resolve("server-ticks.csv"), ticks);
		Files.writeString(dir.resolve("workload.txt"), "seed=" + context.seed() + "\ncenter=" + center
				+ "\npeak=" + peak + "\ncontrol=" + controlCount + "\nnaturalEndTick=" + (removedAt - startTick) + "\noverlapAndRemoval=" + removalVerified + "\n");
	}
}
