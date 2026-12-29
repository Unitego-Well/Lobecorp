package org.unitego.lobecorp.client.animation.player;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.constant.DataTickets;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.loading.math.value.Variable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.util.ClientUtil;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.client.animation.LcClientAnimationResources;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.seedoflight.api.animation.adapter.geckolib.LcGeckoPoseEvaluator;
import org.unitego.seedoflight.api.animation.pose.ILcAnimationQueries;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 按服务端快照时间使用 GeckoLib 5.5.2 原生时间线与骨骼处理器求值，不推进独立时钟或回放关键帧事件。
@SuppressWarnings("UnstableApiUsage")
public class LcPlayerAnimationSampler {
	private static final double TICKS_PER_SECOND = 20;
	private static final Map<ClipKey, NativeClip> CLIPS = new HashMap<>();
	private static @Nullable Object resourceGeneration;
	private static long resourceRevision;

	public static LcSkeletalPose sample(LcAnimationSnapshot snapshot, double timeSeconds, Player player,
	                                    AvatarRenderState state, float partialTick) {
		if (!Double.isFinite(timeSeconds) || timeSeconds < 0) {
			return LcSkeletalPose.empty();
		}

		var clip = clip(snapshot.content(), snapshot.animationName());
		var animation = clip.animation();
		var time = animation.loopType() == LoopType.LOOP && animation.length() > 0
				? timeSeconds % animation.length() : Math.min(timeSeconds, animation.length());
		var point = clip.timeline().createAnimationPoint(time, null, null);
		var renderState = (GeoRenderState) state;
		renderState.addGeckolibData(DataTickets.PARTIAL_TICK, partialTick);
		renderState.addGeckolibData(DataTickets.IS_MOVING, LcClientHeldWeaponAnimations.moving(player));
		var controller = new SnapshotController(point, time, snapshot.speed());
		var queries = queries(animation, snapshot, player, renderState, controller, time, partialTick);
		var sampled = LcGeckoPoseEvaluator.sample(point, queries, partialTick);
		var pose = LcAnimationDefinitions.find(snapshot.definitionId())
				.map(definition -> definition.samplePose(queries, sampled, timeSeconds, snapshot.parameters(),
						name -> LcClientAnimations.auxiliaryClip(snapshot, name))).orElse(sampled);
		return finish(snapshot, pose.overlay(snapshot.poseOverrides()));
	}

	private static NativeClip clip(LcAnimationContent content, String name) {
		var generation = GeckoLibResources.getBakedAnimations();
		var index = LcClientAnimationResources.currentIndex();
		long revision = index == null ? 0 : index.revision();
		if (resourceGeneration != generation || resourceRevision != revision) {
			resourceGeneration = generation;
			resourceRevision = revision;
			CLIPS.clear();
		}

		return CLIPS.computeIfAbsent(new ClipKey(content.version(), name), _ -> {
			var prepared = LcGeckoResources.visualClip(content, name);
			if (prepared == null) {
				prepared = LcGeckoResources.contentClip(content, name);
			}
			var animation = prepared.animation();
			var stage = new AnimationTimeline.Stage(0, animation.length(), false, animation, animation.loopType());
			return new NativeClip(animation, new AnimationTimeline(new AnimationTimeline.Stage[]{stage}));
		});
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	private static PlayerQueries queries(Animation animation, LcAnimationSnapshot snapshot, Player player,
	                                     GeoRenderState state, SnapshotController controller,
	                                     double time, float partialTick) {
		var values = new HashMap<String, Double>();
		snapshot.parameters().forEach((name, value) -> values.put(normalize(name), value));
		values.put(MolangQueries.ANIM_TIME, time);
		if (!snapshot.stopped()) {
			values.put("query.head_x_rotation", (double) player.getViewXRot(partialTick));
		} else {
			values.putIfAbsent("query.head_x_rotation", (double) player.getViewXRot(partialTick));
		}
		values.remove(MolangQueries.LIFE_TIME);
		values.put("query.delta_time", snapshot.paused() || snapshot.stopped() ? 0 : snapshot.speed() / TICKS_PER_SECOND);
		values.putIfAbsent(MolangQueries.CONTROLLER_SPEED, snapshot.speed());
		var nativeValues = new Reference2DoubleOpenHashMap<Variable>();
		var nativeQueries = new LinkedHashSet<Variable>();

		var queryNames = new LinkedHashSet<String>();
		animation.usedVariables().stream().map(Variable::name).filter(name -> name.startsWith("query."))
				.forEach(queryNames::add);
		for (var name : queryNames) {
			if (!MolangQueries.isExistingVariable(name)) {
				continue;
			}

			var variable = MathParser.getVariableFor(name);
			nativeQueries.add(variable);
			var value = values.get(name);

			if (value != null) {
				nativeValues.put(variable, value.doubleValue());
			}
		}

		var viewer = ClientUtil.getClientPlayer();
		var actor = new MolangQueries.Actor<>(player, state, controller, time * TICKS_PER_SECOND, partialTick,
				player.level(), viewer == null ? player : viewer, ClientUtil.getCameraPos());
		// Actor 的类型参数本身不要求 GeoAnimatable；保留真实 Player 供原生 Entity/LivingEntity 查询强转。
		MolangQueries.buildActorVariables((MolangQueries.Actor) actor, nativeQueries, nativeValues);
		return new PlayerQueries(values, nativeValues);
	}

	private static String normalize(String name) {
		if (name.startsWith("q.")) {
			return "query." + name.substring(2);
		}

		if (name.startsWith("v.")) {
			return "variable." + name.substring(2);
		}

		if (name.startsWith("t.")) {
			return "temp." + name.substring(2);
		}

		return name;
	}

	private static LcSkeletalPose finish(LcAnimationSnapshot snapshot, LcSkeletalPose samples) {
		var bones = new LinkedHashMap<>(samples.bones());
		var angles = new LinkedHashMap<>(samples.eulerRotations());

		var rootBone = snapshot.rootBone();
		if (rootBone != null && bones.containsKey(rootBone)) {
			var transform = bones.get(rootBone);
			var position = transform.position();
			var axes = snapshot.rootAxes();
			bones.put(rootBone, new LcTransform(new Vec3(axes.contains(LcRootMotion.Axis.X) ? 0 : position.x,
					axes.contains(LcRootMotion.Axis.Y) ? 0 : position.y,
					axes.contains(LcRootMotion.Axis.Z) ? 0 : position.z), transform.rotation(), transform.scale()));
		}

		return new LcSkeletalPose(bones, angles);
	}

	public static void clear() {
		CLIPS.clear();
		resourceGeneration = null;
	}

	private record ClipKey(String contentVersion, String animationName) {
	}

	private record NativeClip(Animation animation, AnimationTimeline timeline) {
	}

	private static class SnapshotController extends AnimationController<GeoAnimatable> {
		private SnapshotController(AnimationPoint point, double time, double speed) {
			super(_ -> PlayState.CONTINUE);
			animationPoint = point;
			timelineTime = time;
			animationSpeed = speed;
		}
	}

	private record PlayerQueries(Map<String, Double> values,
	                             Reference2DoubleOpenHashMap<Variable> nativeValues) implements ILcAnimationQueries {
		@Override
		public double get(String name) {
			name = normalize(name);
			var value = values.get(name);
			if (value != null) {
				return value;
			}

			if (name.startsWith("query.")) {
				if (MolangQueries.isExistingVariable(name)) {
					var variable = MathParser.getVariableFor(name);
					if (nativeValues.containsKey(variable)) {
						return nativeValues.getDouble(variable);
					}
				}

				return 0;
			}

			return 0;
		}

		@Override
		public void set(String name, double value) {
			name = normalize(name);
			if (name.startsWith("query.")) {
				ILcAnimationQueries.super.set(name, value);
				return;
			}

			values.put(name, value);
		}
	}
}
