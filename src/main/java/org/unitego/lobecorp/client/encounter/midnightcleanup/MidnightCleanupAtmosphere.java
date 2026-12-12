package org.unitego.lobecorp.client.encounter.midnightcleanup;

import com.lowdragmc.lowdraglib2.editor.resource.FilePath;
import com.lowdragmc.lowdraglib2.editor.resource.IResourcePath;
import com.lowdragmc.photon.client.postfx.runtime.PostEffectStack;
import com.lowdragmc.photon.client.postfx.runtime.RenderGraphExecutor;
import com.lowdragmc.photon.client.postfx.runtime.SceneBlit;
import com.lowdragmc.photon.client.postfx.shadergraph.runtime.FullscreenGraphRuntime;
import com.lowdragmc.photon.gui.editor.resource.FullscreenShaderGraphResource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.horde.HordeClient;
import org.unitego.lobecorp.client.horde.HordeIrisShadows;
import org.unitego.lobecorp.client.visual.sky.DirectionalSkyCoverage;
import org.unitego.lobecorp.config.client.HordeVisualConfig;
import org.unitego.lobecorp.util.horde.HordePresenceUtil;
import org.unitego.lobecorp.util.visual.TimelineUtil;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// 事件走廊中的持续氛围；标题寿命、当地尾波与全屏后期请求彼此独立。
public class MidnightCleanupAtmosphere {
	/// 覆盖由24至512格的实际距离推进，横向内缘128格渐强，8刻响应消除位置更新跳变。
	private static final DirectionalSkyCoverage SKY = new DirectionalSkyCoverage(
			new DirectionalSkyCoverage.Profile(MidnightCleanupEncounter.SKY_MINIMUM_COVERAGE, MidnightCleanupEncounter.SKY_NEAR_DISTANCE,
					MidnightCleanupEncounter.SKY_FAR_DISTANCE, MidnightCleanupEncounter.SKY_LATERAL_FADE, MidnightCleanupEncounter.SKY_RESPONSE_TICKS));
	private static final Map<UUID, Opening> started = new LinkedHashMap<>();
	private static final PostEffectStack SCREEN = new PostEffectStack();
	private static ClientLevel world;
	private static double sampledAt = Double.NaN;
	private static UUID selected;
	private static float strength, skyStrength, coverage;
	private static Vec3 direction = new Vec3(0, 0, 1);
	private static IResourcePath effect;
	private static boolean failed;

	public static ResourceManagerReloadListener resourceReloadListener() {
		return MidnightCleanupAtmosphere::reload;
	}

	public static void prepare() {
		if (effect != null || failed) {
			return;
		}

		try {
			var path = new FilePath(MidnightCleanupEncounter.ATMOSPHERE_RESOURCE);
			if (FullscreenShaderGraphResource.INSTANCE.getResourceInstance().getResource(path) == null) {
				throw new IllegalStateException("深夜清扫全屏后期图资源不存在：" + MidnightCleanupEncounter.ATMOSPHERE_RESOURCE);
			}

			effect = path;
		} catch (RuntimeException exception) {
			failed = true;
			Lobecorp.LOGGER.error("Disabling Sweeper screen post-processing for this generation; sky and opening effects remain active", exception);
		}
	}

	/// 入场包是天空和屏幕效果的共同起点，不提前消费世界后期。
	public static void start(UUID event, float yaw) {
		var level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		if (world != level) {
			resetPresence();
			world = level;
		}
		double radians = Math.toRadians(yaw);
		var facing = new Vec3(-Math.sin(radians), 0, Math.cos(radians));
		if (started.putIfAbsent(event, new Opening(level.getGameTime(), facing)) == null
				&& selected == null && skyStrength == 0) {
			selected = event;
			direction = facing;
			SKY.reset(facing);
			coverage = SKY.minimum(facing).coverage();
		}
	}

	public static void remove(UUID event) {
		started.remove(event);
	}

	public static void extract(float partial) {
		if (!HordeIrisShadows.shadowPass()) {
			update(partial);
		}
	}

	/// GUI和手绘制之后、窗口提交之前，用Photon独立栈处理最终画面。
	public static void frameEnd() {
		try {
			var minecraft = Minecraft.getInstance();
			if (minecraft.level == null || minecraft.player == null || HordeIrisShadows.shadowPass()) {
				return;
			}
			if (minecraft.gameRenderer.getGameRenderState().windowRenderState.isMinimized) {
				return;
			}
			float partial = minecraft.isPaused() ? 0 : minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			update(partial);
			if (strength <= 0) {
				return;
			}
			prepare();
			var color = minecraft.getMainRenderTarget().getColorTextureView();
			if (failed || effect == null || color == null) {
				return;
			}

			SCREEN.submit(effect, Map.of("Time", (float) sampledAt / 20), strength);
			var output = SCREEN.consumeAndExecute(RenderGraphExecutor.FrameInputs.of(color, null), null);
			if (output != null) {
				SceneBlit.writeBack(output, color);
			}
		} catch (RuntimeException exception) {
			failed = true;
			Lobecorp.LOGGER.error("Disabling the final Sweeper screen effect for this generation; sky and event effects remain active", exception);
		} finally {
			SCREEN.onFrameEnd();
		}
	}

	public static Sky sky(float partial) {
		update(partial);
		return skyStrength <= 0 ? null : new Sky(direction, skyStrength, coverage, (float) sampledAt);
	}

	private static void update(float partial) {
		var minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		var player = minecraft.player;
		if (level == null || player == null) {
			resetPresence();
			return;
		}
		if (world != level) {
			resetPresence();
			world = level;
		}

		double now = level.getGameTime() + partial;
		if (!Double.isNaN(sampledAt) && now <= sampledAt) {
			return;
		}

		double elapsed = Double.isNaN(sampledAt) ? 0 : Math.clamp(now - sampledAt, 0, MidnightCleanupEncounter.ATMOSPHERE_MAX_ELAPSED_TICKS);
		sampledAt = now;
		var events = MidnightCleanupDisplay.instances();
		HordeClient.ClientHorde chosen = null;
		DirectionalSkyCoverage.Sample chosenSky = null;
		double chosenCoverage = -1;
		boolean insideWave = false;
		boolean enabled = HordeVisualConfig.ENABLED.get() && player.isAlive() && !player.isSpectator();
		if (enabled) {
			var observer = player.position();
			for (var event : events) {
				if (!event.ready || event.failed || event.tide == null) {
					continue;
				}

				double time = event.time(partial);
				if (time >= event.stop + event.length / event.speed) {
					continue;
				}

				double projected = event.tide.particleStation(observer);
				double arrival = HordePresenceUtil.arrival(projected, time, event.speed);
				if (!ensureStarted(event.id, arrival, now)) {
					continue;
				}

				double head = HordePresenceUtil.head(time, event.speed, event.length);
				double tail = HordePresenceUtil.tail(time, event.stop, event.speed, event.length);
				double station = Math.clamp(projected, tail, head);
				var center = event.tide.world(station, 0);
				var forward = event.tide.forward(station);
				double halfWidth = event.rules.width() / 2;
				if (!insideWave) {
					insideWave = HordePresenceUtil.contains(observer, projected,
							station == projected ? center : event.tide.world(projected, 0),
							station == projected ? forward : event.tide.forward(projected), tail, head, halfWidth);
				}

				if (center.distanceTo(observer) > MidnightCleanupEncounter.SKY_FAR_DISTANCE + halfWidth) {
					continue;
				}

				var sample = sampleSky(observer, event.tide.world(head, 0), center, forward, halfWidth, arrival);
				double value = sample.coverage();
				if (chosen == null || event.id.equals(selected) || !chosen.id.equals(selected) && value > chosenCoverage) {
					chosen = event;
					chosenCoverage = value;
					chosenSky = sample;
				}
			}
		}

		UUID pending = chosen == null && enabled ? findPendingOpening(events, now) : null;
		applyAtmosphere(chosen, chosenSky, pending, insideWave, elapsed);
	}

	private static boolean ensureStarted(UUID id, double arrival, double now) {
		if (started.containsKey(id)) {
			return true;
		}
		if (arrival > 0) {
			return false;
		}

		// 已到达的重连快照从当前天空继续，不补播镜头。
		started.put(id, new Opening(now, direction));
		return true;
	}

	private static UUID findPendingOpening(List<HordeClient.ClientHorde> events, double now) {
		UUID pending = null;
		for (var entry : started.entrySet()) {
			if (now - entry.getValue().time() < MidnightCleanupEncounter.OPENING_TICKS
					&& events.stream().noneMatch(event -> event.id.equals(entry.getKey()) && event.ready)) {
				if (entry.getKey().equals(selected)) {
					return selected;
				}

				if (pending == null) {
					pending = entry.getKey();
				}
			}
		}
		return pending;
	}

	private static void applyAtmosphere(HordeClient.ClientHorde chosen, DirectionalSkyCoverage.Sample chosenSky,
	                                    UUID pending, boolean insideWave, double elapsed) {
		skyStrength = stepStrength(skyStrength, chosen == null && pending == null ? 0 : 1, elapsed);
		strength = stepStrength(strength, insideWave ? 1 : 0, elapsed);
		if (chosen != null) {
			selected = chosen.id;
			var sample = SKY.update(chosenSky, elapsed);
			direction = sample.direction();
			coverage = sample.coverage();
		} else if (pending != null) {
			selected = pending;
			var sample = SKY.update(SKY.minimum(started.get(pending).direction()), elapsed);
			direction = sample.direction();
			coverage = sample.coverage();
		} else if (skyStrength == 0) {
			selected = null;
			coverage = 0;
			SKY.reset(direction);
		}
	}

	private static float stepStrength(float current, float target, double elapsed) {
		return (float) (target > current
				? Math.min(target, current + elapsed / MidnightCleanupEncounter.ATMOSPHERE_ENTER_TICKS)
				: Math.max(target, current - elapsed / MidnightCleanupEncounter.ATMOSPHERE_LEAVE_TICKS));
	}

	private static DirectionalSkyCoverage.Sample sampleSky(Vec3 observer, Vec3 head, Vec3 center, Vec3 forward,
	                                                       double halfWidth, double arrival) {
		var sample = SKY.sample(observer, head, center, forward, halfWidth);
		float approach = TimelineUtil.phase((float) arrival, MidnightCleanupEncounter.OPENING_WARNING_TICKS, 0);
		float limit = MidnightCleanupEncounter.SKY_MINIMUM_COVERAGE + MidnightCleanupEncounter.SKY_APPROACH_COVERAGE * approach * approach;
		return new DirectionalSkyCoverage.Sample(sample.direction(), Math.min(sample.coverage(), limit));
	}

	private static void resetPresence() {
		world = null;
		sampledAt = Double.NaN;
		selected = null;
		started.clear();
		strength = skyStrength = coverage = 0;
		SKY.reset(new Vec3(0, 0, 1));
	}

	public static void clear() {
		if (world != Minecraft.getInstance().level || MidnightCleanupDisplay.instances().isEmpty()) {
			resetPresence();
		}
		releaseEffect();
	}

	/// 资源代际只替换后期定义，保留活动遭遇的入场起点和天空进度。
	private static void reload(ResourceManager resources) {
		releaseEffect();
	}

	private static void releaseEffect() {
		SCREEN.onFrameEnd();
		if (effect != null) {
			FullscreenGraphRuntime.invalidate(effect);
		}
		effect = null;
		failed = false;
	}

	private record Opening(double time, Vec3 direction) {
	}

	public record Sky(Vec3 direction, float strength, float coverage, float time) {
	}

}
