package org.unitego.lobecorp.client.animation.player;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.client.animation.LcClientAnimations.PlayerFrame;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip.Channel;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;

/// 状态提取阶段冻结的原生采样、兼容来源与各播放实例的过渡进度。
public record LcPlayerPoseFrame(UUID playerId, double renderTick, List<Layer> layers,
                                Map<Identifier, LcSkeletalPose> externalSources) {
	public LcPlayerPoseFrame {
		layers = List.copyOf(layers);
		externalSources = Map.copyOf(externalSources);
	}

	public boolean active() {
		return !layers.isEmpty();
	}

	public record Layer(PlayerFrame frame, LcSkeletalPose pose, LcPlayerAnimationPolicy policy,
	                    Map<String, Set<Channel>> channels, Map<String, Double> boneWeights) {
	}
}
