package org.unitego.lobecorp.mixin.geckolib.client;

import com.geckolib.animation.state.ControllerState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.client.animation.LcAnimationLodCache.Request;
import org.unitego.lobecorp.client.animation.LcAnimationLodStateAccess;
import org.unitego.lobecorp.client.animation.LcBoneMaskState;
import java.util.Map;

@Mixin(ControllerState.class)
public abstract class ControllerStateLodMixin implements LcAnimationLodStateAccess, LcBoneMaskState {
	@Unique
	private Map<String, Double> lobecorp$boneWeights;

	@Override
	public Map<String, Double> lobecorp$boneWeights() {
		return lobecorp$boneWeights == null ? Map.of() : lobecorp$boneWeights;
	}

	@Override
	public void lobecorp$setBoneWeights(Map<String, Double> weights) {
		lobecorp$boneWeights = weights;
	}
	@Unique
	private @Nullable Request lobecorp$lodRequest;

	@Override
	public @Nullable Request lobecorp$lodRequest() {
		return lobecorp$lodRequest;
	}

	@Override
	public void lobecorp$setLodRequest(@Nullable Request request) {
		lobecorp$lodRequest = request;
	}
}
