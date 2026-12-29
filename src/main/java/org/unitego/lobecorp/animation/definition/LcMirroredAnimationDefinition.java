package org.unitego.lobecorp.animation.definition;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.LcBoneMask;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip.Channel;
import org.unitego.seedoflight.api.animation.resource.LcAnimationMirror;

public class LcMirroredAnimationDefinition extends LcAnimationDefinition {
	private final Identifier derivedAnimation;
	private final LcAnimationDefinition original;
	private final LcAnimationMirror mirror;
	private final List<LcBoneMask> mirroredMasks;
	private final Map<String, Set<Channel>> mirroredPoseChannels;
	private final @Nullable LcPlayerAnimationPolicy mirroredPolicy;

	public LcMirroredAnimationDefinition(Identifier id, LcAnimationDefinition original, LcAnimationMirror mirror) {
		super(original);
		if (original instanceof LcMirroredAnimationDefinition) {
			throw new IllegalArgumentException("镜像注册必须依赖非镜像动画");
		}
		derivedAnimation = id;
		this.original = original;
		this.mirror = mirror;
		mirroredMasks = original.boneMasks().stream().map(mask -> mask.mirrored(mirror::bone)).toList();
		mirroredPoseChannels = original.poseChannels().entrySet().stream()
				.collect(Collectors.toUnmodifiableMap(entry -> mirror.bone(entry.getKey()), Map.Entry::getValue));
		var policy = original.playerPolicy();
		mirroredPolicy = policy == null ? null
				: policy.withBones(policy.bones().stream().map(mirror::bone).collect(Collectors.toSet()));
	}

	@Override
	public List<LcBoneMask> boneMasks() {
		return mirroredMasks;
	}

	@Override
	public Map<String, Set<Channel>> poseChannels() {
		return mirroredPoseChannels;
	}

	@Override
	public @Nullable LcPlayerAnimationPolicy playerPolicy() {
		return mirroredPolicy;
	}

	@Override
	public LcAnimationContent derive(LcAnimationContent content) {
		var source = original.derive(content);
		return LcAnimationContent.of(source.modelId(), derivedAnimation, source.copyModelDefinition(),
				mirror.derive(source.copyAnimationDefinition(), animationName(), source.animationId()));
	}
}
