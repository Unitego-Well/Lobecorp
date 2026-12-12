package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.particle.text.TextParticle;
import org.unitego.lobecorp.client.particle.text.TextParticleClient;
import org.unitego.lobecorp.particle.text.TextGlyphAnimation;
import org.unitego.lobecorp.particle.text.TextGlyphKeyframe;
import org.unitego.lobecorp.particle.text.TextParticleSnapshot;
import org.unitego.lobecorp.particle.text.TextRevealMode;
import org.unitego.lobecorp.text.TextEffects;
import org.unitego.lobecorp.text.TextLayer;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class QueenCalloutPlayback {
	private static final int DEFAULT_DURATION_TICKS = 80;
	private static final int PRIORITY_DURATION_TICKS = 110;
	private static final int MAX_CONCURRENT_CALLOUTS = 7;

	private static final float PHASE_ONE_TEXT_SIZE = 0.65F;
	private static final float PHASE_TWO_TEXT_SIZE = 0.78F;
	private static final float PHASE_THREE_TEXT_SIZE = 0.92F;
	private static final float PHASE_ONE_MAJOR_SIZE = 1.10F;
	private static final float PHASE_TWO_MAJOR_SIZE = 1.22F;
	private static final float PHASE_THREE_MAJOR_SIZE = 1.32F;

	private static final int PHASE_ONE_COLOR = 0xFFFFC4EC;
	private static final int PHASE_ONE_OUTLINE = 0xFF3A0D2E;
	private static final int PHASE_TWO_COLOR = 0xFFFF42A1;
	private static final int PHASE_TWO_OUTLINE = 0xFF280417;
	private static final int PHASE_THREE_COLOR = 0xFFE6192E;
	private static final int PHASE_THREE_OUTLINE = 0xFF140004;

	private static final TextGlyphAnimation PHASE_ONE_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, Vec3.ZERO, new Vec3(0.35, 0.35, 0.35)),
			new TextGlyphKeyframe(6, Vec3.ZERO, new Vec3(1.06, 1.06, 1.06)),
			new TextGlyphKeyframe(10, Vec3.ZERO, new Vec3(1.0, 1.0, 1.0))
	), false);

	private static final TextGlyphAnimation PHASE_TWO_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, new Vec3(0.0, 0.0, -4.0), new Vec3(1.0, 1.0, 1.0)),
			new TextGlyphKeyframe(3, new Vec3(0.0, 0.0, 4.0), new Vec3(1.07, 0.95, 1.0)),
			new TextGlyphKeyframe(6, new Vec3(0.0, 0.0, -4.0), new Vec3(1.0, 1.0, 1.0))
	), true);

	private static final TextGlyphAnimation PHASE_THREE_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, new Vec3(0.0, 0.0, -7.5), new Vec3(1.1, 0.9, 1.0)),
			new TextGlyphKeyframe(2, new Vec3(0.0, 0.0, 7.5), new Vec3(0.9, 1.14, 1.0)),
			new TextGlyphKeyframe(4, new Vec3(0.0, 0.0, -7.5), new Vec3(1.1, 0.9, 1.0))
	), true);

	private static final Codec<Map<String, List<String>>> POOLS_CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf());
	private static final Map<TheQueenOfHatred, QueenCalloutPlayback> ACTIVE = new IdentityHashMap<>();
	private static final Random RANDOM = new Random();
	private static Map<String, List<String>> pools = Map.of();

	private final List<ActiveCallout> activeCallouts = new ArrayList<>();
	private int slotCursor;

	public static void registerReload(AddClientReloadListenersEvent event) {
		event.addListener(Lobecorp.id("queen_callout_pools"), (ResourceManagerReloadListener) manager -> {
			try (var reader = manager.openAsReader(TheQueenOfHatredCallouts.POOLS_FILE)) {
				pools = POOLS_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
			} catch (IOException | RuntimeException exception) {
				Lobecorp.LOGGER.warn("Failed to load Queen of Hatred callout pools", exception);
			}
			clear();
		});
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
		var playback = ACTIVE.computeIfAbsent(queen, _ -> new QueenCalloutPlayback());
		for (int index = 0; index < count; index++) {
			playback.spawnSingle(level, queen, event, pool.get(index), major, index, count);
		}
	}

	private void spawnSingle(ClientLevel level, TheQueenOfHatred queen, CalloutEvent event, String translationKey,
	                         boolean major, int volleyIndex, int volleyCount) {
		while (activeCallouts.size() >= MAX_CONCURRENT_CALLOUTS) {
			ActiveCallout oldest = activeCallouts.removeFirst();
			oldest.particle.remove();
		}

		int phase = event.stylePhase(queen.getPhase());
		float baseSize = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> major ? PHASE_TWO_MAJOR_SIZE : PHASE_TWO_TEXT_SIZE;
			case TheQueenOfHatred.PHASE_THREE -> major ? PHASE_THREE_MAJOR_SIZE : PHASE_THREE_TEXT_SIZE;
			default -> major ? PHASE_ONE_MAJOR_SIZE : PHASE_ONE_TEXT_SIZE;
		};
		float size = volleyIndex == 0 ? baseSize : baseSize * 0.84F;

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

		int slot = (slotCursor++) % 6;
		double angle = Math.toRadians(slot * 60.0 + volleyIndex * (360.0 / Math.max(1, volleyCount))
				+ RANDOM.nextDouble() * 28.0);
		double radius = major ? 3.2 + volleyIndex * 0.9 : 2.4 + RANDOM.nextDouble() * 2.6;
		double heightOffset = queen.getBbHeight() + 1.4 + (slot % 3) * 1.15 + volleyIndex * 0.95;
		Vec3 spawnPos = queen.position().add(Math.cos(angle) * radius, heightOffset, Math.sin(angle) * radius);

		Component component = Component.translatable(translationKey).withStyle(style -> style.withColor(textColor).withBold(major));
		var styled = TextEffects.layers(component, new TextLayer.Outline(outlineColor & 0xffffff, true));
		var rotation = new Vec3(0, 0, RANDOM.nextFloat() * 90.0F - 45.0F);
		var reveal = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> TextRevealMode.CENTER_OUT;
			case TheQueenOfHatred.PHASE_THREE -> TextRevealMode.DIRECT;
			default -> TextRevealMode.LEFT_TO_RIGHT;
		};
		var animation = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_ANIMATION;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_ANIMATION;
			default -> PHASE_ONE_ANIMATION;
		};

		long gameTime = level.getGameTime();
		var snapshot = new TextParticleSnapshot(UUID.randomUUID(), 0, gameTime, styled, spawnPos, rotation, size,
				reveal, 1, animation, Map.of(), 0xff181820, true, 5, true);
		var particle = TextParticleClient.spawnLocal(level, snapshot);
		int duration = major ? PRIORITY_DURATION_TICKS : DEFAULT_DURATION_TICKS;
		activeCallouts.add(new ActiveCallout(particle, gameTime + duration));
	}

	public static void tick() {
		var level = Minecraft.getInstance().level;
		var iterator = ACTIVE.entrySet().iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			var queen = entry.getKey();
			var playback = entry.getValue();
			if (level == null || queen.level() != level || level.getEntity(queen.getId()) != queen || !queen.isAlive()) {
				playback.removeParticles();
				iterator.remove();
			} else {
				playback.expire(level.getGameTime());
			}
		}
	}

	private void expire(long gameTime) {
		activeCallouts.removeIf(callout -> {
			if (gameTime >= callout.expireGameTime) {
				callout.particle.remove();
			}
			return !callout.particle.isAlive();
		});
	}

	public static void clear() {
		ACTIVE.values().forEach(QueenCalloutPlayback::removeParticles);
		ACTIVE.clear();
	}

	private void removeParticles() {
		for (ActiveCallout callout : activeCallouts) {
			callout.particle.remove();
		}
		activeCallouts.clear();
	}

	private static final class ActiveCallout {
		private final TextParticle particle;
		private final long expireGameTime;

		private ActiveCallout(TextParticle particle, long expireGameTime) {
			this.particle = particle;
			this.expireGameTime = expireGameTime;
		}
	}

}
