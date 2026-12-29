package org.unitego.lobecorp.animation.demo;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.registry.animation.LcAnimationExampleDefinitions;
import org.unitego.seedoflight.api.animation.player.LcPlayerRig;

public class LcPlayerAnimationDemo {
	public static final Identifier MODEL_ID = LcPlayerRig.MODEL_ID;
	public static final Identifier ANIMATION_ID = Lobecorp.id("entity/player/example/player_pose");
	public static final String ANIMATION_NAME = "animation.example.player_pose";
	/// 示例切换混合来源的时间，单位为秒。
	public static final double MIX_TIME = 1.5;
	private static final Map<ServerPlayer, LcAnimationInstance> PLAYING = new IdentityHashMap<>();

	public static LcPlayerAnimationPolicy overridePolicy() {
		return LcPlayerAnimationPolicy.fullOverride().withFirstPersonArms(true)
				.withTransitions(LcAnimationPlaybackOptions.DEFAULT.transitions());
	}

	public static LcPlayerAnimationPolicy idlePolicy() {
		return overridePolicy().withSources(Map.of(LcPlayerAnimationSources.VANILLA_IDLE, 1.0));
	}

	public static @Nullable LcAnimationInstance play(ServerPlayer player, Mode mode, LcAnimationPlaybackOptions options) {
		stop(player);
		var instance = LcServerAnimations.play(player, mode.definition());
		if (instance == null || instance.isStopped()) {
			return instance;
		}
		options.apply(instance);
		PLAYING.put(player, instance);
		return instance;
	}

	public static boolean setPaused(ServerPlayer player, boolean paused) {
		var instance = PLAYING.get(player);
		if (instance == null || instance.isStopped()) {
			return false;
		}

		instance.setPaused(paused);
		return true;
	}

	public static boolean setSpeed(ServerPlayer player, double speed) {
		var instance = PLAYING.get(player);
		if (instance == null || instance.isStopped()) {
			return false;
		}

		instance.setSpeed(speed);
		return true;
	}

	public static void stop(ServerPlayer player) {
		var instance = PLAYING.remove(player);

		if (instance != null) {
			instance.stop();
		}
	}

	public static void finish(LcAnimationInstance instance) {
		if (instance.sourceEntity() instanceof ServerPlayer player) {
			PLAYING.remove(player, instance);
		}
	}

	public enum Mode {
		OVERRIDE("override"),
		IDLE("idle"),
		DYNAMIC("dynamic");

		private final String command;

		private Mode(String command) {
			this.command = command;
		}

		public String command() {
			return command;
		}

		public Identifier definitionId() {
			return definition().id();
		}

		public LcAnimationDefinitionRef definition() {
			return switch (this) {
				case OVERRIDE -> LcAnimationExampleDefinitions.PLAYER_OVERRIDE;
				case IDLE -> LcAnimationExampleDefinitions.PLAYER_IDLE;
				case DYNAMIC -> LcAnimationExampleDefinitions.PLAYER_DYNAMIC;
			};
		}
	}
}
