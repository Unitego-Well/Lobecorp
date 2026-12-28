package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.client.window.SubWindowLayer;
import org.unitego.lobecorp.api.client.window.SubWindowOptions;
import org.unitego.lobecorp.api.client.window.SubWindowRenderContext.Frame;
import org.unitego.lobecorp.api.client.window.WindowRect;
import org.unitego.seedoflight.client.particle.text.TextParticleClient;
import org.unitego.seedoflight.client.particle.text.TextParticleLayout;
import org.unitego.lobecorp.client.window.SubWindowManager;
import org.unitego.lobecorp.config.client.ClientConfig;
import org.unitego.lobecorp.config.client.QueenCalloutPlacement;
import org.unitego.seedoflight.client.particle.text.TextParticleRegistration;
import org.unitego.seedoflight.api.text.TextEffects;
import org.unitego.seedoflight.api.text.TextLayer;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class QueenCalloutPlayback implements SubWindowLayer {
	private static final int DEFAULT_DURATION_TICKS = 80;
	private static final int PRIORITY_DURATION_TICKS = 110;
	private static final int MAX_CONCURRENT_CALLOUTS = 7;

	private static final int PHASE_ONE_COLOR = 0xFFFFC4EC;
	private static final int PHASE_ONE_OUTLINE = 0xFF3A0D2E;
	private static final int PHASE_TWO_COLOR = 0xFFFF42A1;
	private static final int PHASE_TWO_OUTLINE = 0xFF280417;
	private static final int PHASE_THREE_COLOR = 0xFFE6192E;
	private static final int PHASE_THREE_OUTLINE = 0xFF140004;

	private static final Codec<Map<String, List<String>>> POOLS_CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf());
	private static final Map<TheQueenOfHatred, QueenCalloutPlayback> ACTIVE = new IdentityHashMap<>();
	private static final Random RANDOM = new Random();
	private static Map<String, List<String>> pools = Map.of();
	private static final CalloutEvent[] WARMUP = {CalloutEvent.ENGAGE, CalloutEvent.PHASE_TWO_TRANSITION,
			CalloutEvent.PHASE_THREE_TRANSITION};
	private static final int CACHE_LIMIT = 32;
	private static final LinkedHashMap<Phrase, QueenCalloutRenderer.Line> TEMPLATES = new LinkedHashMap<>();
	private static Language language;
	private static long layoutEpoch;
	private static boolean unicode;
	private static boolean japanese;
	private static int guiWidth;
	private static int guiHeight;
	private static SubWindowOptions area;

	private final TheQueenOfHatred queen;
	private final List<ActiveCallout> activeCallouts = new ArrayList<>();
	private final QueenCalloutRenderer renderer = new QueenCalloutRenderer();
	private double angle = RANDOM.nextDouble(Math.TAU);
	private boolean dirty = true;
	private boolean changed;
	private double lastTime;
	private QueenCalloutPlacement placement = QueenCalloutPlacement.FREE;
	private QueenCalloutRenderer.Canvas previous;

	private QueenCalloutPlayback(TheQueenOfHatred queen) {
		this.queen = queen;
	}

	public static void registerReload(AddClientReloadListenersEvent event) {
		var reload = Lobecorp.id("queen_callout_pools");
		event.addListener(reload, (ResourceManagerReloadListener) manager -> {
			try (var reader = manager.openAsReader(TheQueenOfHatredCallouts.POOLS_FILE)) {
				pools = POOLS_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
			} catch (IOException | RuntimeException exception) {
				Lobecorp.LOGGER.warn("Failed to load Queen of Hatred callout pools", exception);
			}
			clear();
			TEMPLATES.clear();
			try {
				var client = Minecraft.getInstance();
				refreshFonts(client);
				updateArea(client);
				SubWindowManager.prepareBackend();
				for (var style : WARMUP) {
					var keys = pools.getOrDefault(style.serializedName(), List.of());
					for (int index = 0; index < Math.min(keys.size(), CACHE_LIMIT / WARMUP.length); index++) {
						new Phrase(style.stylePhase(TheQueenOfHatred.PHASE_ONE), keys.get(index), true).template();
					}
				}
			} catch (RuntimeException failure) {
				Lobecorp.LOGGER.warn("Cannot prepare queen callouts during reload", failure);
			}
		});
		event.addDependency(TextParticleRegistration.RELOAD_ID, reload);
		event.addDependency(VanillaClientListeners.SHADERS, reload);
		event.addDependency(org.unitego.seedoflight.SeedOfLight.id("text_shader_stack"), reload);
	}

	public static void play(Player player, int entityId, int poolId) {
		if (!(player.level() instanceof ClientLevel level)
				|| !(level.getEntity(entityId) instanceof TheQueenOfHatred queen) || !queen.isAlive()) {
			return;
		}

		var event = CalloutEvent.fromPoolId(poolId);
		if (event == null) {
			return;
		}

		List<String> pool = new ArrayList<>(pools.getOrDefault(event.serializedName(), List.of()));
		if (pool.isEmpty()) {
			return;
		}
		Collections.shuffle(pool, RANDOM);
		int count = Math.min(event.volleyCount(), pool.size());
		boolean major = event.major() || CalloutEvent.isPriorityPool(poolId);
		var playback = ACTIVE.computeIfAbsent(queen, QueenCalloutPlayback::new);
		int phase = event.stylePhase(queen.getPhase());
		double spawnDistance = player.distanceTo(queen);
		for (int index = 0; index < count; index++) {
			playback.spawnSingle(level.getGameTime(), phase, pool.get(index), major, spawnDistance);
		}
	}

	private void spawnSingle(long gameTime, int phase, String translationKey, boolean major, double spawnDistance) {
		dirty = true;
		if (activeCallouts.size() >= MAX_CONCURRENT_CALLOUTS) activeCallouts.removeFirst();
		var motion = QueenCalloutMotion.create(RANDOM, angle, phase, spawnDistance);
		angle = (angle + Math.PI * (3 - Math.sqrt(5))) % Math.TAU;
		int duration = major ? PRIORITY_DURATION_TICKS : DEFAULT_DURATION_TICKS;
		activeCallouts.add(new ActiveCallout(new Phrase(phase, translationKey, major), motion, gameTime, duration));
	}

	private static Component styledText(int phase, String translationKey, boolean major) {
		int textColor = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_COLOR;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_COLOR;
			default -> PHASE_ONE_COLOR;
		};
		int outlineColor = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_OUTLINE;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_OUTLINE;
			default -> PHASE_ONE_OUTLINE;
		};

		Component component = Component.translatable(translationKey).withStyle(style -> style.withColor(textColor).withBold(major));
		return TextEffects.layers(component, new TextLayer.Outline(outlineColor & 0xffffff, true));
	}

	public static void tick() {
		var level = Minecraft.getInstance().level;
		var iterator = ACTIVE.entrySet().iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			var queen = entry.getKey();
			var playback = entry.getValue();
			if (level == null || queen.level() != level || level.getEntity(queen.getId()) != queen || !queen.isAlive()) {
				playback.close();
				iterator.remove();
			} else {
				long now = level.getGameTime();
				playback.dirty |= playback.activeCallouts.removeIf(line -> now - line.started >= line.duration);
				if (playback.activeCallouts.isEmpty()) playback.renderer.hide();
			}
		}
	}

	private static void refreshFonts(Minecraft client) {
		if (language != Language.getInstance() || layoutEpoch != TextParticleClient.layoutEpoch()
				|| unicode != client.options.forceUnicodeFont().get() || japanese != client.options.japaneseGlyphVariants().get()) {
			language = Language.getInstance();
			layoutEpoch = TextParticleClient.layoutEpoch();
			unicode = client.options.forceUnicodeFont().get();
			japanese = client.options.japaneseGlyphVariants().get();
			TEMPLATES.clear();
			for (var playback : ACTIVE.values()) {
				playback.dirty = true;
				for (var line : playback.activeCallouts) line.layout = null;
			}
		}
	}

	private static void updateArea(Minecraft client) {
		var main = client.getWindow();
		int width = main.getGuiScaledWidth();
		int height = main.getGuiScaledHeight();
		if (guiWidth == width && guiHeight == height) return;
		area = width > 0 && height > 0 ? QueenCalloutRenderer.area(width, height) : null;
		guiWidth = width;
		guiHeight = height;
	}

	public static void syncWindows() {
		if (ACTIVE.isEmpty()) return;
		var client = Minecraft.getInstance();
		refreshFonts(client);
		updateArea(client);
		if (area == null) return;
		var placement = ClientConfig.QUEEN_CALLOUT_PLACEMENT.get();
		for (var playback : ACTIVE.values()) {
			playback.placement = placement;
			if (!playback.activeCallouts.isEmpty()) playback.renderer.show(area, playback);
		}
	}

	@Override
	public boolean extendToWorkArea() {
		return placement == QueenCalloutPlacement.FREE;
	}

	@Override
	public WindowRect prepare(Frame frame, WindowRect game, WindowRect area) {
		var client = Minecraft.getInstance();
		if (client.player == null || client.level != queen.level() || !queen.isAlive()) {
			dirty = true;
			renderer.reset();
			return WindowRect.EMPTY;
		}
		var canvas = new QueenCalloutRenderer.Canvas(area, game, frame.guiScale(), placement);
		double time = client.level.getGameTime() + (double) frame.partialTick();
		changed = dirty || time != lastTime || !canvas.equals(previous);
		if (!changed) return renderer.overflow();
		dirty = false;
		lastTime = time;
		previous = canvas;
		renderer.reset();
		for (var line : activeCallouts) {
			if (line.layout == null) line.layout = line.phrase.template().instantiate();
			renderer.add(canvas, line.layout, line.motion, time - line.started, line.duration);
		}
		return renderer.overflow();
	}

	@Override
	public boolean changed() {
		return changed;
	}

	@Override
	public void draw(RenderTarget target, WindowRect viewport, boolean overflow) {
		renderer.flush(target, viewport, overflow);
	}

	public static void clear() {
		ACTIVE.values().forEach(QueenCalloutPlayback::close);
		ACTIVE.clear();
	}

	private void close() {
		renderer.close();
		activeCallouts.clear();
	}

	private record Phrase(int phase, String key, boolean major) {
		QueenCalloutRenderer.Line template() {
			var template = TEMPLATES.get(this);
			if (template != null) return template;
			var text = styledText(phase, key, major);
			template = QueenCalloutRenderer.prepare(TextParticleLayout.create(Minecraft.getInstance().font, text, 0));
			if (TEMPLATES.size() >= CACHE_LIMIT) TEMPLATES.pollFirstEntry();
			TEMPLATES.put(this, template);
			return template;
		}
	}

	private static final class ActiveCallout {
		private final Phrase phrase;
		private final QueenCalloutMotion motion;
		private final long started;
		private final int duration;
		private QueenCalloutRenderer.Line layout;

		private ActiveCallout(Phrase phrase, QueenCalloutMotion motion, long started, int duration) {
			this.phrase = phrase;
			this.motion = motion;
			this.started = started;
			this.duration = duration;
		}
	}

}
