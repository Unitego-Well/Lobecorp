package org.unitego.lobecorp.client.window;

import org.unitego.seedoflight.client.window.SubWindowManager;
import org.unitego.seedoflight.client.window.WindowLayout;
import org.unitego.abnormalities.QueenLines;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;
import com.zhongbai233.bench.api.neoforge.client.BenchClientPose;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenario;
import com.zhongbai233.bench.api.neoforge.client.BenchClientStepResult;
import com.zhongbai233.bench.api.neoforge.client.BenchPoseHold;
import net.minecraft.server.MinecraftServer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.opengl.ARBRobustness;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL45C;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.User32;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.seedoflight.api.client.window.SubWindow;
import org.unitego.seedoflight.api.client.window.WindowRect;
import org.unitego.lobecorp.client.development.DevelopmentWindowPolicy;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.QueenCalloutPlayback;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.QueenVertexProbe;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

public final class QueenWindowScenario implements BenchClientScenario {
	public static final String ID = "lobecorp.queen-windows";
	private static final BenchMetricDescriptor OWNERS = new BenchMetricDescriptor(
			"lobecorp.queen_windows.owners", "count", MetricDirection.NEUTRAL);
	private static SubWindow.Mode route;
	private static boolean maximized;
	private static final Map<String, long[]> COSTS = new HashMap<>();
	private static final boolean READY_WORLD = Boolean.getBoolean("lobecorp.queen.readyWorld");
	private static boolean tracking;
	private static int frameTick;
	private final List<Readback> readbacks = new ArrayList<>();
	private final List<TheQueenOfHatred> queens = new ArrayList<>();
	private final Map<Integer, SubWindow> owners = new HashMap<>();
	private final JsonArray samples = new JsonArray();
	private final QueenVertexProbe vertices = new QueenVertexProbe();
	private MinecraftServer server;
	private BenchPoseHold camera;
	private BenchClientPose previous;
	private int stable;
	private int ticks;
	private long firstFrame;
	private long steadyStart;
	private long steadyEnd;
	private long lastFrame;

	public static void recordCost(String stage, long elapsed) {
		var cost = COSTS.computeIfAbsent(stage, _ -> new long[5]);
		if (cost[0]++ == 0) cost[1] = elapsed;
		if (elapsed > cost[2]) {
			cost[2] = elapsed;
			cost[4] = frameTick;
		}
		cost[3] += elapsed;
	}

	public static void recordFrame(long elapsed) {
		if (tracking) recordCost(frameTick < 0 ? "preparation" : frameTick < 95 ? "firstAndSwitch"
				: frameTick < 120 ? "sustained" : "dismissal", elapsed);
	}

	public static Object benchLayout(Object snapshot) {
		var layout = (WindowLayout) snapshot;
		if (route == null || layout.pixelWidth() <= 0 || layout.pixelHeight() <= 0) return layout;
		return new WindowLayout(layout.desktop(), layout.pixelWidth(), layout.pixelHeight(), layout.guiScale(),
				route != SubWindow.Mode.SUSPENDED, layout.nativeSupported(), route == SubWindow.Mode.COMPOSITE && !maximized,
				maximized, layout.workArea());
	}

	@Override
	public void setup(BenchClientContext context) throws ReflectiveOperationException {
		COSTS.clear();
		frameTick = -1;
		tracking = true;
		if (!DevelopmentWindowPolicy.backgroundMode()) throw new IllegalStateException("Background client required");
		var random = QueenCalloutPlayback.class.getDeclaredField("RANDOM");
		random.setAccessible(true);
		((Random) random.get(null)).setSeed(7);
		server = Objects.requireNonNull(context.minecraft().getSingleplayerServer());
		var dimension = context.level().dimension();
		var origin = context.player().position();
		previous = context.automation().pose();
		camera = context.automation().holdPose(BenchClientPose.lookingAt(origin.x, origin.y + 1.6, origin.z,
				origin.x, origin.y + 1, origin.z + 7));
		server.submit(() -> {
			var level = Objects.requireNonNull(server.getLevel(dimension));
			for (int offset : new int[]{-2, 2}) {
				var queen = new TheQueenOfHatred(level);
				queen.setNoAi(true);
				queen.setNoGravity(true);
				queen.setPersistenceRequired();
				queen.setInvulnerable(true);
				queen.setPos(origin.add(offset, 0, 7));
				queen.setYRot(180);
				queen.setYHeadRot(180);
				queen.yBodyRot = 180;
				if (!level.addFreshEntity(queen)) throw new IllegalStateException("Queen spawn rejected");
				queens.add(queen);
			}
		}).join();
		Lobecorp.LOGGER.info("QUEEN_WINDOWS spawned={} pid={} origin={}",
				queens.stream().map(TheQueenOfHatred::getId).toList(), ProcessHandle.current().pid(), origin);
	}

	@Override
	public BenchClientStepResult stabilize(BenchClientContext context) {
		if (queens.stream().anyMatch(queen -> !(context.level().getEntity(queen.getId()) instanceof TheQueenOfHatred))) {
			if (++stable > 300) throw new AssertionError("Two queens not tracked");
			return BenchClientStepResult.CONTINUE;
		}
		if (READY_WORLD && (server.getWorldScreenshotFile().filter(Files::isRegularFile).isEmpty()
				|| !context.minecraft().levelRenderer.hasRenderedAllSections())) {
			if (++stable > 600) throw new AssertionError("World icon or rendered sections not ready");
			return BenchClientStepResult.CONTINUE;
		}
		return context.minecraft().screen == null && context.minecraft().getOverlay() == null
				&& context.environment().isFrameStable(10) ? BenchClientStepResult.COMPLETE : BenchClientStepResult.CONTINUE;
	}

	@Override
	public BenchClientStepResult warmup(BenchClientContext context) {
		route = SubWindow.Mode.NATIVE;
		return BenchClientStepResult.COMPLETE;
	}

	private void emit(QueenLines.Event event) {
		long started = System.nanoTime();
		server.submit(() -> queens.forEach(queen -> queen.emitCallout(event, true))).join();
		recordCost("serverEmit", System.nanoTime() - started);
	}

	@Override
	public BenchClientStepResult measure(BenchClientContext context) throws Exception {
		frameTick = ticks;
		int count = 0;
		for (var queen : queens) {
			if (context.level().getEntity(queen.getId()) instanceof TheQueenOfHatred tracked && tracked.isAlive()) count++;
		}
		if (ticks < 124 && count != 2) throw new AssertionError("Lost a queen during simultaneous playback");
		context.metrics().record(OWNERS, count);
		switch (ticks++) {
			case 0 -> {
				firstFrame = context.frames().sampleCount();
				emit(QueenLines.Event.ENGAGE);
			}
			case 16 -> sample(context, 2, 2);
			case 20 -> emit(QueenLines.Event.PHASE_TWO_TRANSITION);
			case 36 -> sample(context, 2, 5);
			case 40 -> {
				maximized = true;
				route = SubWindow.Mode.COMPOSITE;
				emit(QueenLines.Event.PHASE_THREE_TRANSITION);
			}
			case 50 -> sample(context, 2, 7);
			case 53 -> maximized = false;
			case 60 -> sample(context, 2, 7);
			case 64 -> route = SubWindow.Mode.SUSPENDED;
			case 72 -> sample(context, 2, 7);
			case 75 -> route = SubWindow.Mode.NATIVE;
			case 90 -> {
				sample(context, 2, 7);
				lastFrame = context.frames().sampleCount();
			}
			case 95 -> steadyStart = context.frames().sampleCount();
			case 120 -> {
				steadyEnd = context.frames().sampleCount();
				sample(context, 2, 7);
			}
			case 124 -> server.submit(() -> queens.getFirst().discard()).join();
			case 135 -> sample(context, 1, 1);
			case 165 -> {
				sample(context, 1, 0);
				server.submit(() -> queens.getLast().discard()).join();
			}
			case 180 -> {
				sample(context, 0, 0);
				return BenchClientStepResult.COMPLETE;
			}
		}
		return BenchClientStepResult.CONTINUE;
	}

	private static Object field(Object owner, String name) throws ReflectiveOperationException {
		var type = owner == null ? SubWindowManager.class : owner.getClass();
		var field = type.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}

	private void sample(BenchClientContext context, int expected, int minimumLines) throws ReflectiveOperationException {
		var windows = (List<?>) field(null, "WINDOWS");
		if (windows.size() != expected) throw new AssertionError("t=" + ticks + " windows=" + windows.size() + " expected=" + expected);
		var sample = new JsonObject();
		sample.addProperty("tick", ticks - 1);
		sample.addProperty("requestedRoute", maximized ? "MAXIMIZED" : route.name());
		sample.addProperty("actualFocus", context.minecraft().getWindow().isFocused());
		var overlay = field(null, "OVERLAY");
		var surface = field(overlay, "surface");
		boolean presented = (boolean) field(overlay, "presented");
		sample.addProperty("nativeWindows", surface == null ? 0 : 1);
		sample.addProperty("presented", presented);
		if ((route == SubWindow.Mode.COMPOSITE || expected == 0) && surface != null) {
			throw new AssertionError("Expected no native window when compositing or closed");
		}
		if (presented) {
			sample.addProperty("directDrawable", field(surface, "drawable") != null);
			var layout = (WindowLayout) field(overlay, "layout");
			var viewport = (WindowRect) field(overlay, "viewport");
			var texture = (TextureTarget) field(overlay, "texture");
			long handle = (long) field(surface, "handle");
			int[] left = new int[1], top = new int[1], width = new int[1], height = new int[1];
			GLFW.glfwGetWindowPos(handle, left, top);
			GLFW.glfwGetWindowSize(handle, width, height);
			var actual = new WindowRect(left[0], top[0], width[0], height[0]);
			if (!layout.workArea().contains(actual) || !actual.equals(field(surface, "bounds")) || texture.getDepthTexture() != null) {
				throw new AssertionError("Unexpected native area or depth attachment: " + actual + " work=" + layout.workArea());
			}
			if (Platform.get() == Platform.WINDOWS) {
				long hwnd = GLFWNativeWin32.glfwGetWin32Window(handle);
				long main = GLFWNativeWin32.glfwGetWin32Window(context.minecraft().getWindow().handle());
				if (User32.GetWindowLongPtr(hwnd, -8) != main || GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_FLOATING) != 0) {
					throw new AssertionError("Shared surface is not owned by the game or is topmost");
				}
			}
			if (steadyEnd != 0) {
				long started = System.nanoTime();
				queueReadback(texture, viewport, layout.game(), sample);
				recordCost("queueReadback", System.nanoTime() - started);
			}
			sample.addProperty("bounds", actual.toString());
			sample.addProperty("workArea", layout.workArea().toString());
			sample.addProperty("pixels", texture.width * texture.height);
		}
		var entries = new JsonArray();
		boolean needsNative = false;
		for (var item : windows) {
			var window = (SubWindow) item;
			var playback = (QueenCalloutPlayback) field(window, "renderer");
			var queen = (TheQueenOfHatred) field(playback, "queen");
			int lines = ((List<?>) field(playback, "activeCallouts")).size();
			if (context.level().getEntity(queen.getId()) != queen || lines < minimumLines || lines > 7
					|| (minimumLines == 0 && lines != 0)) throw new AssertionError("Queen identity or line count: " + lines);
			var old = owners.putIfAbsent(queen.getId(), window);
			if (old != null && old != window) throw new AssertionError("Recreated a queen window");
			boolean paused = minimumLines == 0 || route == SubWindow.Mode.SUSPENDED;
			if (paused != (window.mode() == SubWindow.Mode.SUSPENDED) || window.mode() == SubWindow.Mode.CLOSED) {
				throw new AssertionError("Unexpected layer mode: " + window.mode());
			}
			needsNative |= window.mode() == SubWindow.Mode.NATIVE;
			var detail = new JsonObject();
			detail.addProperty("queenId", queen.getId());
			detail.addProperty("mode", window.mode().name());
			detail.addProperty("lines", lines);
			if (!paused) {
				var renderer = field(playback, "renderer");
				if (ticks - 1 == 90) vertices.select((Map<?, ?>) field(field(renderer, "inside"), "groups"));
				int inside = (int) field(field(renderer, "inside"), "count");
				int outside = (int) field(field(renderer, "outside"), "count");
				detail.addProperty("insideGlyphs", inside);
				detail.addProperty("outsideGlyphs", outside);
				if (inside + outside == 0 || (route == SubWindow.Mode.COMPOSITE && outside != 0)) {
					throw new AssertionError("Missing glyphs or unexpected overflow");
				}
			}
			entries.add(detail);
		}
		if (GLFW.glfwGetCurrentContext() != context.minecraft().getWindow().handle()) throw new AssertionError("Main context not restored");
		if (presented != needsNative) throw new AssertionError("Layer and output mismatch");
		sample.add("layers", entries);
		samples.add(sample);
		Lobecorp.LOGGER.info("QUEEN_WINDOWS {}", sample);
	}

	private void queueReadback(TextureTarget target, WindowRect viewport, WindowRect game, JsonObject sample) {
		var texture = (GlTexture) Objects.requireNonNull(target.getColorTexture());
		int size = Math.multiplyExact(Math.multiplyExact(target.width, target.height), 4);
		int previous = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
		int pack = GL33C.glGetInteger(GL33C.GL_PIXEL_PACK_BUFFER_BINDING);
		int[] keys = {GL33C.GL_PACK_ALIGNMENT, GL33C.GL_PACK_ROW_LENGTH, GL33C.GL_PACK_SKIP_PIXELS, GL33C.GL_PACK_SKIP_ROWS};
		int[] saved = new int[keys.length];
		for (int index = 0; index < keys.length; index++) saved[index] = GL33C.glGetInteger(keys[index]);
		int buffer = GL33C.glGenBuffers();
		if (buffer == 0) throw new AssertionError("Cannot allocate readback buffer");
		readbacks.add(new Readback(buffer, target.width, target.height, viewport, game, sample));
		try {
			GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER, buffer);
			GL33C.glBufferData(GL33C.GL_PIXEL_PACK_BUFFER, size, GL33C.GL_STREAM_READ);
			for (int index = 0; index < keys.length; index++) GL33C.glPixelStorei(keys[index], index == 0 ? 1 : 0);
			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture.glId());
			int width = GL33C.glGetTexLevelParameteri(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_TEXTURE_WIDTH);
			int height = GL33C.glGetTexLevelParameteri(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_TEXTURE_HEIGHT);
			if (width != target.width || height != target.height) throw new AssertionError("Unexpected texture size");
			if (GL.getCapabilities().OpenGL45) {
				GL45C.glGetnTexImage(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, size, 0L);
			} else if (GL.getCapabilities().GL_ARB_robustness) {
				ARBRobustness.glGetnTexImageARB(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, size, 0L);
			} else {
				throw new IllegalStateException("Bench requires bounded texture readback");
			}
			if (GL33C.glGetError() != GL33C.GL_NO_ERROR) throw new AssertionError("GL error reading shared texture");
		} finally {
			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, previous);
			for (int index = 0; index < keys.length; index++) GL33C.glPixelStorei(keys[index], saved[index]);
			GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER, pack);
		}
	}

	private record Readback(int buffer, int width, int height, WindowRect viewport, WindowRect game, JsonObject sample) {
		int finish() {
			int pack = GL33C.glGetInteger(GL33C.GL_PIXEL_PACK_BUFFER_BINDING);
			GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER, buffer);
			try {
				var bytes = Objects.requireNonNull(GL33C.glMapBuffer(GL33C.GL_PIXEL_PACK_BUFFER, GL33C.GL_READ_ONLY));
				int ink = 0;
				try {
					for (int row = 0; row < height; row++) {
						int vertical = viewport.top() + (height - 1 - row) * viewport.height() / height;
						for (int column = 0; column < width; column++) {
							if (bytes.get((row * width + column) * 4 + 3) == 0) continue;
							int horizontal = viewport.left() + column * viewport.width() / width;
							if (horizontal < 0 || horizontal >= game.width() || vertical < 0 || vertical >= game.height()) ink++;
						}
					}
				} finally {
					if (!GL33C.glUnmapBuffer(GL33C.GL_PIXEL_PACK_BUFFER)) throw new AssertionError("Invalid readback");
				}
				sample.addProperty("outsideInk", ink);
				return ink;
			} finally {
				GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER, pack);
			}
		}
	}

	@Override
	public void verify(BenchClientContext context) throws Exception {
		tracking = false;
		int nativeSamples = 0;
		for (var pending : readbacks) {
			long started = System.nanoTime();
			if (pending.finish() > 0) nativeSamples++;
			recordCost("finishReadback", System.nanoTime() - started);
		}
		if (samples.size() != 10 || nativeSamples == 0 || owners.size() != 2 || lastFrame <= firstFrame
				|| steadyStart < lastFrame || steadyEnd <= steadyStart
				|| owners.values().stream().anyMatch(window -> window.mode() != SubWindow.Mode.CLOSED)) {
			throw new AssertionError("Incomplete two-queen run");
		}
		var report = new JsonObject();
		var costs = new JsonObject();
		COSTS.forEach((stage, cost) -> {
			var timing = new JsonObject();
			timing.addProperty("count", cost[0]);
			timing.addProperty("firstMs", cost[1] / 1e6);
			timing.addProperty("maxMs", cost[2] / 1e6);
			timing.addProperty("maxTick", cost[4]);
			timing.addProperty("meanMs", cost[3] / (1e6 * cost[0]));
			costs.add(stage, timing);
		});
		report.add("costs", costs);
		report.addProperty("readyWorldDiagnostic", READY_WORLD);
		report.add("vertexComparison", vertices.compare());
		report.addProperty("nativeInkSamples", nativeSamples);
		report.addProperty("hiddenNativeWindows", true);
		report.addProperty("injectedLayout", true);
		report.addProperty("dualFrames", lastFrame - firstFrame);
		report.addProperty("steadyStartFrame", steadyStart - firstFrame);
		report.addProperty("steadyEndFrame", steadyEnd - firstFrame);
		report.add("samples", samples);
		var path = context.resultDirectory().resolve("artifacts/custom/queen-windows.json");
		Files.createDirectories(path.getParent());
		Files.writeString(path, report.toString());
		context.artifacts().register(path, "application/json");
	}

	@Override
	public void teardown(BenchClientContext context) {
		tracking = false;
		route = null;
		maximized = false;
		for (var pending : readbacks) GL33C.glDeleteBuffers(pending.buffer());
		readbacks.clear();
		try {
			if (server != null) server.submit(() -> queens.forEach(queen -> {
				if (!queen.isRemoved()) queen.discard();
			})).join();
		} finally {
			if (camera != null) camera.close();
			if (previous != null) context.automation().setPose(previous);
		}
	}
}
