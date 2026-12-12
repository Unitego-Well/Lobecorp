package org.unitego.lobecorp.client.window;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.client.window.SubWindow;
import org.unitego.lobecorp.api.client.window.SubWindowLayer;
import org.unitego.lobecorp.api.client.window.SubWindowOptions;
import org.unitego.lobecorp.api.client.window.SubWindowRenderContext.Frame;
import org.unitego.lobecorp.api.client.window.SubWindowRenderer;
import org.unitego.lobecorp.api.client.window.WindowRect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class SubWindowManager {
	private static final List<ManagedWindow> WINDOWS = new ArrayList<>();
	private static final SharedOverlay OVERLAY = new SharedOverlay();
	private static final Comparator<ManagedWindow> LAYER_ORDER = Comparator.comparingInt(window -> window.order);
	private static long frameNumber;
	private static long mainHandle;
	private static boolean stopping;
	private static boolean sortNeeded;

	private SubWindowManager() {}

	public static void prepareBackend() {
		RenderSystem.assertOnRenderThread();
		var client = Minecraft.getInstance();
		if (stopping || client.level != null || !WINDOWS.isEmpty()) return;
		var layout = WindowSynchronizer.snapshot(client);
		if (!layout.nativeSupported() || layout.maximized() || layout.fullscreen() || layout.workArea().empty()
				|| layout.desktop().contains(layout.workArea())) return;
		NativeSurface.checkCompatibility(layout.workArea());
	}

	public static SubWindow open(SubWindowOptions options, SubWindowRenderer renderer) {
		var content = new TextureLayer(renderer);
		content.owner = layer(0, options, content);
		return content.owner;
	}

	public static SubWindow layer(int order, SubWindowOptions options, SubWindowLayer renderer) {
		RenderSystem.assertOnRenderThread();
		if (stopping) throw new IllegalStateException("Client is stopping");
		var window = new ManagedWindow(order, options, renderer);
		sortNeeded |= !WINDOWS.isEmpty() && WINDOWS.getLast().order > order;
		WINDOWS.add(window);
		return window;
	}

	public static void render() {
		if (WINDOWS.isEmpty()) return;
		boolean visible = false;
		for (var layer : WINDOWS) {
			if (layer.isVisible()) {
				visible = true;
				break;
			}
		}
		if (!visible) {
			WINDOWS.removeIf(layer -> layer.mode() == SubWindow.Mode.CLOSED);
			if (WINDOWS.isEmpty()) OVERLAY.close();
			else OVERLAY.park(System.nanoTime());
			return;
		}
		var client = Minecraft.getInstance();
		mainHandle = client.getWindow().handle();
		var layout = WindowSynchronizer.snapshot(client);
		var frame = new Frame(++frameNumber, System.nanoTime(),
				client.getDeltaTracker().getGameTimeDeltaPartialTick(false), layout.guiScale());
		render(layout, frame, client.getMainRenderTarget());
	}

	static void render(WindowLayout layout, Frame frame, RenderTarget main) {
		if (sortNeeded) {
			WINDOWS.sort(LAYER_ORDER);
			sortNeeded = false;
		}
		var game = layout.game();
		var overflow = WindowRect.EMPTY;
		boolean dirty = false;
		boolean follow = true;
		boolean nativeAllowed = OVERLAY.available(frame.timeNanos()) && layout.allowsOverflow();
		int count = WINDOWS.size();
		for (int index = 0; index < count; index++) {
			var layer = WINDOWS.get(index);
			try {
				var region = layer.prepare(layout, frame, game, nativeAllowed);
				layer.draw(main, game, false);
				if (!region.empty() && layer.isVisible()) {
					overflow = overflow.union(region);
					follow &= layer.options().space() == SubWindowOptions.Space.GUI;
				}
			} catch (RuntimeException failure) {
				layer.close();
				Lobecorp.LOGGER.error("Closed failed window layer {}", layer.options(), failure);
			}
			dirty |= layer.takeDirty();
		}
		if (!OVERLAY.present(layout, frame.timeNanos(), overflow, dirty, follow, WINDOWS, count)) {
			WINDOWS.forEach(ManagedWindow::fallback);
		}
		WINDOWS.removeIf(window -> window.mode() == SubWindow.Mode.CLOSED);
		if (WINDOWS.isEmpty()) OVERLAY.close();
	}

	public static void onMainWindowMove(long handle, int left, int top) {
		if (handle == mainHandle && mainHandle != 0) OVERLAY.follow(left, top);
	}

	public static void stop() {
		stopping = true;
		mainHandle = 0;
		WINDOWS.forEach(ManagedWindow::close);
		WINDOWS.clear();
		OVERLAY.close();
	}
}
