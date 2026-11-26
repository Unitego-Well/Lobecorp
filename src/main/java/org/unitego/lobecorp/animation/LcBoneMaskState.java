package org.unitego.lobecorp.animation;

import java.util.Map;

public interface LcBoneMaskState {
	Map<String, Double> lobecorp$boneWeights();

	void lobecorp$setBoneWeights(Map<String, Double> weights);
}
