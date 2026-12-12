package org.unitego.lobecorp.animation.player;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.LinkedHashMap;
import java.util.Map;

/// 玩家动画层的注册顺序权重；数值只决定合成先后，不是姿态混合比例。
public final class PlayerAnimationLayers {
	public static final Identifier REGULAR = Lobecorp.id("regular");
	public static final Identifier POSTURE = Lobecorp.id("posture");
	public static final Identifier ACTION = Lobecorp.id("action");
	public static final Identifier DECORATION = Lobecorp.id("decoration");
	private static final Map<Identifier, Integer> WEIGHTS = new LinkedHashMap<>();

	static {
		register(REGULAR, 0);
		register(POSTURE, 500);
		register(ACTION, 1000);
		register(DECORATION, 5000);
	}

	private PlayerAnimationLayers() {
	}

	public static void register(Identifier id, int weight) {
		if (WEIGHTS.putIfAbsent(id, weight) != null) {
			throw new IllegalArgumentException("Duplicate player animation layer: " + id);
		}
	}

	public static int weight(Identifier id) {
		var weight = WEIGHTS.get(id);
		if (weight == null) {
			throw new IllegalArgumentException("Unknown player animation layer: " + id);
		}
		return weight;
	}
}
