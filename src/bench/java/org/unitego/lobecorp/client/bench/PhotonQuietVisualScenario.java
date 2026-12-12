package org.unitego.lobecorp.client.bench;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;
import com.zhongbai233.bench.api.neoforge.client.BenchClientPose;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenario;
import com.zhongbai233.bench.api.neoforge.client.BenchClientStepResult;
import com.zhongbai233.bench.api.neoforge.client.BenchPoseHold;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.client.photon.runtime.PhotonGeoEffect;
import org.unitego.lobecorp.config.bench.LobecorpBenchConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/// Photon 视觉诊断；指定发布资源时以两次独立播放采集供人工评估的帧。
public class PhotonQuietVisualScenario implements BenchClientScenario {
	private static final int SHOT_TICKS = 60;
	private final String resource = System.getProperty("lobecorp.photon.previewFx");
	private final List<CompletableFuture<Path>> frames = new ArrayList<>();
	private FX definition;
	private BlockPos origin;
	private BenchClientPose originalPose;
	private BenchPoseHold camera;
	private PhotonGeoEffect effect;
	private Path directory;
	private boolean originalHud;
	private int stableTicks;
	private int tick;

	@Override
	public void setup(BenchClientContext context) throws Exception {
		if (resource == null) {
			PhotonQuietMatrixCapture.setup(context, PhotonQuietMatrixCapture.Variant.LASER3);
			return;
		}
		definition = Objects.requireNonNull(FXHelper.getFX(Identifier.parse(resource)), "Photon 资源未加载：" + resource);
		directory = Files.createDirectories(context.resultDirectory().resolve("artifacts/photon-preview"));
	}

	@Override
	public BenchClientStepResult stabilize(BenchClientContext context) {
		if (resource == null) {
			return BenchClientStepResult.COMPLETE;
		}

		var player = context.player().blockPosition();
		if (context.minecraft().screen != null || context.minecraft().getOverlay() != null
				|| !context.level().hasChunkAt(player)) {
			stableTicks = 0;
			return BenchClientStepResult.CONTINUE;
		}

		if (origin == null) {
			origin = new BlockPos(player.getX(), context.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					player.getX(), player.getZ()), player.getZ());
			originalPose = context.automation().pose();
			originalHud = context.minecraft().options.hideGui;
			context.minecraft().options.hideGui = true;
			placeCamera(context, false);
		}

		return ++stableTicks >= LobecorpBenchConfig.STABILIZE_TICKS
				&& context.environment().isFrameStable(LobecorpBenchConfig.STABLE_FRAMES)
				? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
	}

	private void placeCamera(BenchClientContext context, boolean oblique) {
		if (camera != null) {
			camera.close();
		}
		double x = origin.getX() + 0.5;
		double y = origin.getY() + 0.05;
		double z = origin.getZ() + 0.5;
		var pose = BenchClientPose.lookingAt(x, y + (oblique ? 4.6 : 8.5), z - (oblique ? 8.0 : 2.4), x, y, z);
		context.automation().setPose(pose);
		camera = context.automation().holdPose(pose);
	}

	@Override
	public BenchClientStepResult measure(BenchClientContext context) throws Exception {
		if (resource == null) {
			return PhotonQuietMatrixCapture.step(context);
		}
		if (tick >= SHOT_TICKS * 2) {
			return frames.stream().allMatch(CompletableFuture::isDone) ? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
		}
		if (context.minecraft().screen != null || context.minecraft().getOverlay() != null) {
			throw new IllegalStateException("Photon 预览画面被界面遮挡，帧序号：" + tick);
		}
		boolean oblique = tick >= SHOT_TICKS;
		int frame = tick % SHOT_TICKS;
		if (frame == 0 && oblique) {
			placeCamera(context, true);
		}
		if (frame == 4) {
			if (effect != null) {
				effect.close();
			}
			effect = new PhotonGeoEffect(definition, context.level());
			effect.anchor(new Vector3f(origin.getX() + 0.5f, origin.getY() + 0.05f, origin.getZ() + 0.5f),
					new Quaternionf(), new Vector3f(1));
			effect.start();
		}
		String shot = oblique ? "oblique" : "top";
		var path = directory.resolve(String.format(Locale.ROOT, "%s-%03d.png", shot, frame));
		var saved = new CompletableFuture<Path>();
		frames.add(saved);
		var target = context.minecraft().getMainRenderTarget();
		int scale = target.width >= 1920 && target.width % 2 == 0 && target.height % 2 == 0 ? 2 : 1;
		Screenshot.takeScreenshot(target, scale, image -> {
			try (image) {
				image.writeToFile(path);
				saved.complete(path);
			} catch (IOException failure) {
				saved.completeExceptionally(failure);
			}
		});
		tick++;
		return BenchClientStepResult.CONTINUE;
	}

	@Override
	public void verify(BenchClientContext context) throws Exception {
		if (resource == null) {
			PhotonQuietMatrixCapture.verifyVisual(context);
			return;
		}
		for (var frame : frames) {
			context.artifacts().register(frame.join(), "image/png");
		}
	}

	@Override
	public void teardown(BenchClientContext context) throws Exception {
		if (resource == null) {
			PhotonQuietMatrixCapture.teardown(context);
			return;
		}
		if (effect != null) {
			effect.close();
		}
		if (camera != null) {
			camera.close();
		}
		if (originalPose != null) {
			context.automation().setPose(originalPose);
			context.minecraft().options.hideGui = originalHud;
		}
	}
}
