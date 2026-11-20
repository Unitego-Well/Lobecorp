package org.unitego.lobecorp.registry.client.animation;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.pose.ILcAnimationQueries;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public class LcAnimationVisualPoses {
	private static final Map<Identifier, Function<Sample, LcSkeletalPose>> SAMPLERS = new HashMap<>();

	public static void register(LcAnimationDefinitionRef definition, Function<Sample, LcSkeletalPose> sampler) {
		if (SAMPLERS.putIfAbsent(definition.id(), Objects.requireNonNull(sampler)) != null) {
			throw new IllegalStateException("Duplicate visual pose sampler: " + definition.id());
		}
	}

	public static boolean isRegistered(Identifier definition) {
		return SAMPLERS.containsKey(definition);
	}

	public static @Nullable LcSkeletalPose sample(LcAnimationSnapshot snapshot, LcSkeletalPose base,
	                                           double timeSeconds, ILcAnimationQueries queries) {
		var sampler = SAMPLERS.get(snapshot.definitionId());
		return sampler == null ? null : sampler.apply(new Sample(snapshot, base, timeSeconds, queries));
	}

	/// 仅提供当前渲染时间、资源姿态与权威参数，不执行服务端行为回调。
	public record Sample(LcAnimationSnapshot snapshot, LcSkeletalPose base, double timeSeconds,
	                     ILcAnimationQueries queries) {
	}
}
