package org.unitego.lobecorp.animation.bench;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.renderer.base.GeoRenderState;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4d;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

public class GeckoNativeEvaluationProbe {
	private static final Map<String, Compiled> CACHE = new HashMap<>();

	public static float defaultPartialTick() {
		return new GeoRenderState.Impl().getPartialTick();
	}

	public static float suppliedPartialTick() {
		GeoRenderState state = new GeoRenderState() {
			private final Map<DataTicket<?>, Object> data = new HashMap<>();

			@Override
			public Map<DataTicket<?>, Object> getDataMap() {
				return data;
			}

			@Override
			public float getPartialTick() {
				return .375f;
			}
		};
		return state.getPartialTick();
	}

	public static Map<String, double[]> boneMatrices(GeckoEvaluationFixtures.Fixture fixture, double time) {
		var sampled = sample(fixture, time);
		var model = CACHE.get(fixture.id()).model();
		var skeleton = LcSkeleton.parse(fixture.model());
		var applied = new ArrayList<BoneSnapshot>();
		try {
			sampled.bones().forEach((name, transform) -> model.getBone(name).ifPresent(bone -> {
				var angles = sampled.rotationAngles(name);
				var state = BoneSnapshot.create(bone)
						.setTranslation((float) transform.position().x * 16, (float) transform.position().y * 16,
								(float) -transform.position().z * 16)
						.setRotation((float) -angles.x, (float) angles.y, (float) -angles.z)
						.setScale((float) transform.scale().x, (float) transform.scale().y, (float) transform.scale().z);
				state.apply();
				applied.add(state);
			}));
			var result = new LinkedHashMap<String, double[]>();
			for (String name : skeleton.bones().keySet()) {
				var target = model.getBone(name).orElseThrow();
				var chain = new ArrayList<GeoBone>();
				for (var bone = target; bone != null; bone = bone.parent()) {
					chain.addFirst(bone);
				}
				var matrix = new Matrix4d();
				for (var bone : chain) {
					var state = bone.frameSnapshot;
					if (state != null) {
						matrix.translate(-state.getTranslateX() / 16.0, state.getTranslateY() / 16.0,
								state.getTranslateZ() / 16.0);
					}
					matrix.translate(bone.pivotX() / 16.0, bone.pivotY() / 16.0, bone.pivotZ() / 16.0)
							.rotateZYX(bone.baseRotZ() + (state == null ? 0 : state.getRotZ()),
									bone.baseRotY() + (state == null ? 0 : state.getRotY()),
									bone.baseRotX() + (state == null ? 0 : state.getRotX()));
					if (state != null) {
						matrix.scale(state.getScaleX(), state.getScaleY(), state.getScaleZ());
					}
					if (bone != target) {
						matrix.translate(-bone.pivotX() / 16.0, -bone.pivotY() / 16.0, -bone.pivotZ() / 16.0);
					}
				}
				var basis = new Matrix4d().scaling(-1, 1, -1);
				result.put(name, new Matrix4d(basis).mul(matrix).mul(basis).get(new double[16]));
			}
			return result;
		} finally {
			applied.forEach(BoneSnapshot::cleanup);
		}
	}

	public static LcSkeletalPose sample(GeckoEvaluationFixtures.Fixture fixture, double seconds) {
		var compiled = CACHE.computeIfAbsent(fixture.id(), ignored -> compile(fixture));
		var parser = compiled.parser();
		var animation = compiled.animation();
		var model = compiled.model();
		double time = animation.loopType() == LoopType.LOOP && animation.length() > 0
				? seconds % animation.length() : Math.min(seconds, animation.length());
		var timeline = new AnimationTimeline(new AnimationTimeline.Stage[]{
				new AnimationTimeline.Stage(0, animation.length(), false, animation, animation.loopType())});
		var point = timeline.createAnimationPoint(time, null, null);
		var render = new GeoRenderState.Impl();
		var state = new ControllerState(point, null, -1, 0, false, null, render, new Reference2DoubleOpenHashMap<>());
		var bones = new LinkedHashMap<String, BoneSnapshot>();
		for (var boneAnimation : animation.boneAnimations()) {
			model.getBone(boneAnimation.boneName()).ifPresent(bone -> bones.put(bone.name(), BoneSnapshot.create(bone)));
		}
		return parser.evaluate(GeckoEvaluationFixtures.queries(time), () -> {
			AnimationProcessor.createBoneSnapshots(state, name -> Optional.ofNullable(bones.get(name)));
			var values = new LinkedHashMap<String, double[]>();
			bones.forEach((name, bone) -> values.put(name, new double[]{bone.getTranslateX(), bone.getTranslateY(),
					bone.getTranslateZ(), bone.getRotX(), bone.getRotY(), bone.getRotZ(),
					bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()}));
			return GeckoEvaluationFixtures.pose(values);
		});
	}

	private static Compiled compile(GeckoEvaluationFixtures.Fixture fixture) {
		var parser = new LcMolangParser();
		var loader = new GeckoLibGsonLoader();
		var id = Identifier.fromNamespaceAndPath("lobecorp", "probe");
		var animation = loader.bakeGeckoLibAnimationsFile(id,
				JsonParser.parseString(fixture.animation()).getAsJsonObject(), parser).getAnimation(fixture.clip());
		var model = loader.bakeGeckoLibModelFile(id, JsonParser.parseString(fixture.model()).getAsJsonObject());
		return new Compiled(parser, animation, model);
	}

	private record Compiled(LcMolangParser parser, Animation animation,
	                        BakedGeoModel model) {
	}
}
