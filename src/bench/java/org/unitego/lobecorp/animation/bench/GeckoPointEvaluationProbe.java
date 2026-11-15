package org.unitego.lobecorp.animation.bench;

import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.loading.definition.animation.ActorAnimations;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.animation.adapter.geckolib.LcMolangParser;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class GeckoPointEvaluationProbe {
	private static final Map<String, Compiled> CACHE = new HashMap<>();

	public static LcSkeletalPose sample(GeckoEvaluationFixtures.Fixture fixture, double seconds) {
		var compiled = CACHE.computeIfAbsent(fixture.id(), ignored -> {
			var parser = new LcMolangParser();
			var animation = ActorAnimations.GSON.fromJson(fixture.animation(), ActorAnimations.class)
					.bake(Identifier.fromNamespaceAndPath("lobecorp", "probe"), parser).getAnimation(fixture.clip());
			return new Compiled(parser, animation);
		});
		var animation = compiled.animation();
		double time = animation.loopType() == LoopType.LOOP && animation.length() > 0
				? seconds % animation.length() : Math.min(seconds, animation.length());
		var point = AnimationPoint.createFor(animation, null, animation.loopType(), time);
		return compiled.parser().evaluate(GeckoEvaluationFixtures.queries(time), () -> {
			var output = new LinkedHashMap<String, double[]>();
			for (int boneIndex = 0; boneIndex < animation.boneAnimations().length; boneIndex++) {
				var values = new double[9];
				int offset = 0;
				for (var transform : new AnimationPoint.Transform[]{AnimationPoint.Transform.TRANSLATION,
						AnimationPoint.Transform.ROTATION, AnimationPoint.Transform.SCALE}) {
					for (var axis : AnimationPoint.Axis.values()) {
						var from = point.getCurrentKeyframe(boneIndex, transform, axis);
						var to = point.getNextKeyframe(boneIndex, transform, axis);
						double value = transform == AnimationPoint.Transform.SCALE ? 1 : 0;
						if (from != null && to != null) {
							double delta = to.length() == 0 ? 0 : (point.animTime() - from.startTime()) / to.length();
							value = (float) new EasingState(to.easingType(), to.easingArgs(), delta,
									from.endValue().get(null), to.endValue().get(null)).interpolate(null);
						}
						values[offset++] = value;
					}
				}
				output.put(animation.boneAnimations()[boneIndex].boneName(), values);
			}
			return GeckoEvaluationFixtures.pose(output);
		});
	}

	private record Compiled(LcMolangParser parser, Animation animation) {
	}
}
