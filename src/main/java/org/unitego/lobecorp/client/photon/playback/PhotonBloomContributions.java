package org.unitego.lobecorp.client.photon.playback;

import java.util.HashMap;
import java.util.Map;

/// 原生基线只在渲染提交时读取，贡献始终保留未限幅值。
public final class PhotonBloomContributions {
	public static final PhotonBloomContributions RENDER = new PhotonBloomContributions();

	private final Map<Object, Map<Object, Double>> targets = new HashMap<>();

	void put(Object target, Object owner, double value) {
		if (!Double.isFinite(value)) {
			throw new IllegalArgumentException("泛光贡献必须是有限数值。");
		}
		targets.computeIfAbsent(target, _ -> new HashMap<>()).put(owner, value);
	}

	void release(Object target, Object owner) {
		var values = targets.get(target);
		if (values != null) {
			values.remove(owner);
			if (values.isEmpty()) {
				targets.remove(target);
			}
		}
	}

	public float intensity(Object target, float nativeIntensity) {
		var values = targets.get(target);
		if (values == null) {
			return nativeIntensity;
		}
		double sum = nativeIntensity;
		for (double value : values.values()) {
			sum += value;
		}
		return (float) Math.clamp(sum, 0, 1);
	}

	int owners(Object target) {
		var values = targets.get(target);
		return values == null ? 0 : values.size();
	}
}
