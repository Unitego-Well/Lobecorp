package org.unitego.lobecorp.client.animation;

import java.util.Map;

public interface LcBoneMaskState {
	Map<String, Double> lobecorp$boneWeights();

	void lobecorp$setBoneWeights(Map<String, Double> weights);
}
