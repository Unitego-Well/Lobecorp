package org.unitego.lobecorp.animation.definition;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.pose.LcAnimationClip;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcAnimationMirror;

import java.util.stream.Collectors;

public class LcMirroredAnimationDefinition extends LcAnimationDefinition {
	private final Identifier derivedAnimation;
	private final LcAnimationDefinition original;
	private final LcAnimationMirror mirror;
	private final @Nullable LcPlayerAnimationPolicy mirroredPolicy;
	private @Nullable LcAnimationContent cached;
	private @Nullable LcSkeleton cachedSkeleton;
	private @Nullable LcAnimationClip cachedClip;
	private @Nullable String sourceVersion;

	public LcMirroredAnimationDefinition(Identifier id, LcAnimationDefinition original, LcAnimationMirror mirror) {
		super(original);
		if (original instanceof LcMirroredAnimationDefinition) {
			throw new IllegalArgumentException("镜像注册必须依赖非镜像动画");
		}
		derivedAnimation = id;
		this.original = original;
		this.mirror = mirror;
		var policy = original.playerPolicy();
		mirroredPolicy = policy == null ? null
				: policy.withBones(policy.bones().stream().map(mirror::bone).collect(Collectors.toSet()));
	}

	@Override
	public @Nullable LcPlayerAnimationPolicy playerPolicy() {
		return mirroredPolicy;
	}

	@Override
	public synchronized LcAnimationContent derive(LcAnimationContent content) {
		if (cached != null && content.version().equals(sourceVersion)) {
			return cached;
		}

		var source = original.derive(content);
		cached = LcAnimationContent.of(source.modelId(), derivedAnimation, source.modelJson(),
				mirror.derive(source.animationJson(), animationName(), source.animationId()));
		cachedSkeleton = LcSkeleton.parse(cached.modelJson());
		cachedClip = LcAnimationClip.parse(cached.animationJson(), animationName());
		sourceVersion = content.version();
		return cached;
	}

	@Override
	public synchronized LcSkeleton skeleton(LcAnimationContent content) {
		return cached != null && cached.version().equals(content.version()) && cachedSkeleton != null
				? cachedSkeleton : super.skeleton(content);
	}

	@Override
	public synchronized LcAnimationClip clip(LcAnimationContent content) {
		return cached != null && cached.version().equals(content.version()) && cachedClip != null
				? cachedClip : super.clip(content);
	}
}
