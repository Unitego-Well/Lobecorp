package org.unitego.lobecorp.client.bench;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenario;
import com.zhongbai233.bench.api.neoforge.client.BenchClientStepResult;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.client.photon.playback.WarpAnchorRiftPlayback;
import org.unitego.containment.WarpAnchorRift;
import org.unitego.containment.WarpAnchorRiftClient;
import java.util.function.BiConsumer;
import org.unitego.lobecorp.registry.world.item.FoodItems;
import org.unitego.lobecorp.registry.world.item.WarpItems;
import org.unitego.containment.WarpAnchor;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/// 复用同一份平坦世界规则和迁跃锚输入，首次与复放各有独立时间窗口。
public final class PhotonRiftSamplingScenario implements BenchClientScenario {
	private static final int CASTS = 3;
	private static final int HOLD_TICKS = 43;
	private static final long WARMUP_NS = TimeUnit.SECONDS.toNanos(10);
	private static final long PRE_CAST_NS = TimeUnit.SECONDS.toNanos(3);
	private static final long CAST_INTERVAL_NS = TimeUnit.SECONDS.toNanos(6);
	private static PhotonRiftSamplingScenario active;

	private final String mode = System.getProperty("lobecorp.bench.riftSampling", "off");
	private final boolean detailed = !mode.equals("off");
	private final boolean expectedShaders = Boolean.getBoolean("lobecorp.bench.riftShaders");
	private final PhotonRiftFrameCapture capture = new PhotonRiftFrameCapture(detailed);
	private final long[] input = new long[CASTS];
	private final long[] open = new long[CASTS];
	private final long[] openElapsed = new long[CASTS];
	private final long[] cancel = new long[CASTS];
	private CompletableFuture<Void> prepared;
	private BiConsumer<Level, WarpAnchorRift> originalPlayback;
	private FXRuntime playback;
	private FXRuntime previousPlayback;
	private UUID playerId;
	private CameraType originalCamera;
	private PhotonBenchSpark spark;
	private long warmupAt;
	private long nextCast;
	private int trial;
	private int measureTick;
	private int releaseAt;
	private int opened;
	private int cancelled;
	private int played;
	private int released;
	private boolean sampling;
	private boolean stopped;
	private boolean unexpectedTransfer;

	public static void frameEnd() {
		var scenario = active;
		if (scenario != null && scenario.detailed) {
			scenario.capture.render();
		}
	}

	private static void observe(Level level, WarpAnchorRift payload, boolean finished) {
		var scenario = active;
		if (scenario == null || !scenario.sampling || scenario.trial == 0 || !payload.owner().equals(scenario.playerId)) {
			return;
		}
		int index = scenario.trial - 1;
		switch (payload.phase()) {
			case OPEN -> {
				if (!finished) {
					scenario.opened++;
					scenario.open[index] = System.nanoTime();
					return;
				}
				if (scenario.detailed) {
					scenario.openElapsed[index] = System.nanoTime() - scenario.open[index];
				}
				var pos = BlockPos.containing(payload.origin());
				for (var effect : BlockEffectExecutor.CACHE.getOrDefault(pos, List.of())) {
					if (effect instanceof WarpAnchorRiftPlayback && effect.level == level) {
						var runtime = effect.getRuntime();
						if (runtime != null && runtime != scenario.previousPlayback && runtime.isValid() && !runtime.sections().isReleased()) {
							scenario.playback = runtime;
							scenario.previousPlayback = runtime;
							scenario.played++;
							break;
						}
					}
				}
			}
			case CANCEL -> {
				if (!finished) {
					scenario.cancelled++;
					scenario.cancel[index] = System.nanoTime();
				} else if (scenario.playback != null && scenario.playback.sections().isReleased()) {
					scenario.released++;
					scenario.playback = null;
				}
			}
			case TRANSFER -> scenario.unexpectedTransfer = true;
		}
	}

	@Override
	public void setup(BenchClientContext context) {
		var minecraft = context.minecraft();
		var server = minecraft.getSingleplayerServer();
		if (server == null) {
			throw new IllegalStateException("裂缝基准需要独立集成世界");
		}
		if (IrisApi.getInstance().isShaderPackInUse() != expectedShaders) {
			throw new IllegalStateException("Iris 实际渲染模式与本轮设置不符");
		}
		playerId = minecraft.player.getUUID();
		originalCamera = minecraft.options.getCameraType();
		minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		prepared = server.submit(() -> {
			var player = server.getPlayerList().getPlayer(playerId);
			var level = player.level();
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 56, -90);
			player.teleportTo(level, 56.5, y, -89.5,
					Set.of(), 77.75f, 25.35f, false);
			var anchor = new ItemStack(WarpItems.WARP_ANCHOR.get());
			WarpAnchor.recordDeparture(anchor, player);
			player.setItemInHand(InteractionHand.MAIN_HAND, anchor);
			player.getInventory().add(new ItemStack(FoodItems.CANNED_ENKEPHALIN.get(), 32));
			player.inventoryMenu.broadcastChanges();
		});
		active = this;
		originalPlayback = WarpAnchorRiftClient.setPlayback((level, payload) -> {
			observe(level, payload, false);
			originalPlayback.accept(level, payload);
			observe(level, payload, true);
		});
		capture.attach();
		if (mode.equals("full")) {
			spark = PhotonBenchSpark.start(minecraft, "rift-sampling");
		}
	}

	@Override
	public BenchClientStepResult stabilize(BenchClientContext context) {
		if (!prepared.isDone()) {
			return BenchClientStepResult.CONTINUE;
		}
		prepared.join();
		var item = context.minecraft().player.getMainHandItem();
		var anchor = WarpAnchor.read(item).orElse(WarpAnchor.EMPTY);
		if (!item.is(WarpItems.WARP_ANCHOR.get()) || anchor.anchor().isEmpty()) {
			return BenchClientStepResult.CONTINUE;
		}
		return spark == null || spark.poll() ? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
	}

	@Override
	public BenchClientStepResult warmup(BenchClientContext context) {
		long now = System.nanoTime();
		if (warmupAt == 0) {
			warmupAt = now;
		}
		return now - warmupAt >= WARMUP_NS ? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
	}

	@Override
	public BenchClientStepResult measure(BenchClientContext context) {
		var minecraft = context.minecraft();
		long now = System.nanoTime();
		measureTick++;
		if (nextCast == 0) {
			sampling = true;
			capture.start();
			nextCast = now + PRE_CAST_NS;
		}
		if (releaseAt != 0 && measureTick >= releaseAt) {
			releaseInput(minecraft);
		}
		if (now < nextCast) {
			return BenchClientStepResult.CONTINUE;
		}
		if (opened != trial || cancelled != trial || played != trial || released != trial || unexpectedTransfer) {
			throw new IllegalStateException("迁跃锚实际播放或收尾未与回包配对，触发 " + trial + "，开启 " + opened
					+ "，取消 " + cancelled + "，播放 " + played + "，释放 " + released + "，意外传送 " + unexpectedTransfer);
		}
		if (trial == CASTS) {
			if (!stopped) {
				stopped = true;
				sampling = false;
				capture.stop();
				if (spark != null) {
					spark.stop();
				}
			}
			return spark == null || spark.poll() ? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
		}
		var anchor = WarpAnchor.read(minecraft.player.getMainHandItem()).orElse(WarpAnchor.EMPTY);
		if (anchor.returnPoint().isPresent()) {
			throw new IllegalStateException("取消蓄力后不应产生返回点");
		}
		input[trial++] = System.nanoTime();
		minecraft.options.keyUse.setDown(true);
		releaseAt = measureTick + HOLD_TICKS;
		if (!minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND).consumesAction()) {
			throw new IllegalStateException("迁跃锚未进入蓄力");
		}
		nextCast = now + CAST_INTERVAL_NS;
		return BenchClientStepResult.CONTINUE;
	}

	@Override
	public void verify(BenchClientContext context) throws Exception {
		if (capture.frameCount() < 2 || opened != CASTS || cancelled != CASTS) {
			throw new IllegalStateException("裂缝测量未收集到完整的帧或回包");
		}
		var summary = capture.summary();
		summary.addProperty("mode", mode);
		summary.addProperty("shader_active", IrisApi.getInstance().isShaderPackInUse());
		var minecraft = context.minecraft();
		summary.addProperty("width", minecraft.getWindow().getWidth());
		summary.addProperty("height", minecraft.getWindow().getHeight());
		summary.addProperty("window_active", minecraft.isWindowActive());
		summary.addProperty("station", minecraft.player.blockPosition().toShortString());
		summary.addProperty("playback_confirmed", played);
		summary.addProperty("release_confirmed", released);
		var shots = new JsonArray();
		for (int index = 0; index < CASTS; index++) {
			var shot = new JsonObject();
			shot.addProperty("input_ns", input[index]);
			shot.addProperty("open_ns", open[index]);
			shot.addProperty("cancel_ns", cancel[index]);
			if (detailed) {
				shot.addProperty("open_elapsed_ns", openElapsed[index]);
			}
			shots.add(shot);
		}
		summary.add("shots", shots);
		if (spark != null) {
			spark.archive(context);
			summary.add("spark", spark.snapshot());
		}
		long exportStart = System.nanoTime();
		context.artifacts().write("rift-sampling-frames.csv", "text/csv", capture.csv());
		summary.addProperty("frame_csv_export_ns", System.nanoTime() - exportStart);
		context.artifacts().write("rift-sampling.json", "application/json", summary.toString());
	}

	@Override
	public void teardown(BenchClientContext context) {
		active = null;
		if (originalPlayback != null) {
			WarpAnchorRiftClient.setPlayback(originalPlayback);
			originalPlayback = null;
		}
		capture.detach();
		var minecraft = context.minecraft();
		if (releaseAt != 0) {
			releaseInput(minecraft);
		}
		if (originalCamera != null) {
			minecraft.options.setCameraType(originalCamera);
		}
		if (spark != null) {
			spark.close();
		}
	}

	private void releaseInput(Minecraft minecraft) {
		releaseAt = 0;
		minecraft.options.keyUse.setDown(false);
		if (minecraft.player != null && minecraft.gameMode != null
				&& minecraft.player.getUseItem().is(WarpItems.WARP_ANCHOR.get())) {
			minecraft.gameMode.releaseUsingItem(minecraft.player);
		}
	}
}
