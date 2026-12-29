package org.unitego.lobecorp.client.item.weapon;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.client.render.IrisRenderBridge;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions.*;

/// 拟态边狱公司（084）风格世界空间刀光三通道渲染器：
/// Pass 1：沿武器骨骼采样绘制纯手绘炭墨血斩世界条带（UV 流向扭曲 + 灼红侵蚀消散）；
/// Pass 2：在刀光之上独立覆盖绘制朝向相机（Billboard）防重叠拟态大眼并滞留一瞬；
/// Pass 3：随挥砍轨迹向外飘散的亮红血火星与炭黑墨点。
public class MimicryWeaponTrail {
	private static final Map<Identifier, Window> WINDOWS = new HashMap<>();
	private static final Map<UUID, Stroke> ACTIVE = new HashMap<>();
	private static final ArrayList<Stroke> VISIBLE = new ArrayList<>();
	private static final List<EyeOverlay> EYES = new ArrayList<>();
	private static final List<Spark> SPARKS = new ArrayList<>();
	private static final RenderType[] STRIP = ribbonTypes("mimicry_ribbon");
	private static final RenderType[] EYE = spriteTypes("mimicry_eyes", "mimicry_eyes");
	private static final RenderType[] SPARK = spriteTypes("mimicry_sparks", "mimicry_sparks");
	private static final RenderType[] NEEDLE = spriteTypes("mimicry_needle", "mimicry_needle");
	private static final RenderType[] BURST = spriteTypes("mimicry_burst", "mimicry_burst");
	private static final double EYE_SPAWN_INTERVAL = 0.90;
	private static final double EYE_MIN_SEPARATION_SQR = 0.78 * 0.78;
	private static final double SPARK_SPAWN_INTERVAL = 0.28;
	private static final int MAX_TOTAL_SPARKS = 180;
	/// 保留独立悬浮眼系统，拟态大刀主刀光改用内嵌动态模糊眼贴图，不在刀光轨迹上重复生成悬浮眼粒子。
	private static final boolean SPAWN_TRAIL_EYES = false;
	private static Vec3 camera = Vec3.ZERO;
	private static double clock;
	private static @Nullable Vec3 charge;
	private static double chargeTime;

	static {
		window(MIMICRY_LIGHT_1.id(), MIMICRY_LIGHT_1_LEFT.id(), 7 / 24.0, 11 / 24.0);
		window(MIMICRY_LIGHT_2.id(), MIMICRY_LIGHT_2_LEFT.id(), 7 / 24.0, 0.5);
		window(MIMICRY_LIGHT_3.id(), MIMICRY_LIGHT_3_LEFT.id(), 6 / 24.0, 0.5);
		window(MIMICRY_HEAVY.id(), MIMICRY_HEAVY_LEFT.id(), 21 / 24.0, 1);
		window(MIMICRY_COUNTER.id(), MIMICRY_COUNTER_LEFT.id(), 13 / 36.0, 0.5);
		window(MIMICRY_COUNTER_FOLLOW_UP.id(), MIMICRY_COUNTER_FOLLOW_UP_LEFT.id(), 18 / 36.0, 0.75);
	}

	private static void window(Identifier right, Identifier left, double start, double end) {
		WINDOWS.put(right, new Window(start, end, "right_item"));
		WINDOWS.put(left, new Window(start, end, "left_item"));
	}

	private static class Window {
		final double start;
		final double end;
		final String bone;

		Window(double start, double end, String bone) {
			this.start = start;
			this.end = end;
			this.bone = bone;
		}
	}

	public static double renderClockSeconds(ClientLevel level) {
		return clock > 0 ? clock : level.getGameTime() / 20.0;
	}

	public static @Nullable Vec3 recentChargeAnchor(double maxAgeSeconds) {
		return clock - chargeTime <= maxAgeSeconds ? charge : null;
	}

	/// 在蓄力完成或重斩命中点直接生成一枚焦点边狱拟态大眼。
	public static void spawnAccentEye(Vec3 center, float halfWidth, boolean blue) {
		EYES.add(new EyeOverlay(center, halfWidth, halfWidth * 0.42F, blue, clock));
	}

	/// 在蓄力完成或命中点喷射一圈亮红血火星与炭黑墨点。
	public static void spawnSparkBurst(ClientLevel level, Vec3 center, Vec3 biasDir, int count, double speed) {
		var random = level.getRandom();
		double now = renderClockSeconds(level);
		for (int i = 0; i < count; i++) {
			var spread = new Vec3(
					random.nextDouble() - 0.5,
					random.nextDouble() - 0.35,
					random.nextDouble() - 0.5
			);
			var dir = spread.lengthSqr() > 1.0e-5 ? spread.normalize() : new Vec3(0.0, 1.0, 0.0);
			if (biasDir.lengthSqr() > 1.0e-5) {
				dir = dir.scale(0.65).add(biasDir.scale(0.55)).normalize();
			}
			var vel = dir.scale(speed * (0.55 + random.nextDouble() * 0.90));
			boolean inkFleck = (i % 3) == 0;
			float size = inkFleck ? (0.08F + random.nextFloat() * 0.06F) : (0.12F + random.nextFloat() * 0.09F);
			double life = 0.36 + random.nextDouble() * 0.24;
			if (SPARKS.size() >= MAX_TOTAL_SPARKS) {
				SPARKS.removeFirst();
			}
			SPARKS.add(new Spark(center, vel, size, inkFleck, now, life));
		}
	}

	public static void tick() {
		var minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		if (level == null || minecraft.isPaused()) {
			return;
		}
		for (var snapshot : LcClientAnimations.snapshots()) {
			var id = snapshot.definitionId();
			if (!(id.equals(MIMICRY_HEAVY.id()) || id.equals(MIMICRY_HEAVY_LEFT.id()))
					|| !(level.getEntity(snapshot.ownerEntityId()) instanceof Player player) || !player.isAlive()) {
				continue;
			}
			if (!snapshot.paused() && Math.max(snapshot.timeSeconds(), LcClientAnimations.animationTime(snapshot.instanceId(), 1)) >= 20.2 / 24.0) {
				continue;
			}
			var pose = LcClientAnimations.visualPose(snapshot.instanceId(), 1);
			var root = LcClientAnimations.worldTransform(snapshot.instanceId(), 1);
			var skeleton = LcGeckoResources.skeleton(snapshot.content());
			if (pose != null && root != null && skeleton != null) {
				charge = LcTransform.fromMatrix(skeleton.anchorMatrix(pose, WINDOWS.get(id).bone, null, root)).position();
				chargeTime = renderClockSeconds(level);
				MimicryCombatEffects.sampleChargeEnergy(level, charge);
			}
		}
		SPARKS.removeIf(spark -> {
			if (clock - spark.born >= spark.lifetime) {
				return true;
			}
			spark.step();
			return false;
		});
	}

	public static void extract(ExtractLevelRenderStateEvent event) {
		var minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		if (level == null) {
			clear();
			return;
		}
		camera = event.getCamera().position();
		if (minecraft.isPaused()) {
			return;
		}
		float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		clock = (level.getGameTime() + partial) / 20.0;
		var seen = new HashSet<UUID>();
		for (var snapshot : LcClientAnimations.snapshots()) {
			var window = WINDOWS.get(snapshot.definitionId());
			var id = snapshot.instanceId();
			if (window == null || !(level.getEntity(snapshot.ownerEntityId()) instanceof Player player) || !player.isAlive()) {
				continue;
			}
			var root = LcClientAnimations.worldTransform(id, partial);
			if (root == null) {
				continue;
			}
			seen.add(id);
			double time = LcClientAnimations.animationTime(id, partial);
			var stroke = ACTIVE.get(id);
			if (stroke == null || stroke.snapshot.playbackRevision() != snapshot.playbackRevision() || stroke.window != window) {
				if (stroke != null) {
					stroke.finish();
				}
				stroke = new Stroke(snapshot, window, root, Math.min(time, LcClientAnimations.animationTime(id, 0)));
				ACTIVE.put(id, stroke);
			}
			stroke.snapshot = snapshot;
			stroke.advance(time, root);
		}
		ACTIVE.entrySet().removeIf(entry -> {
			if (seen.contains(entry.getKey())) {
				return false;
			}
			entry.getValue().finish();
			return true;
		});
		VISIBLE.removeIf(stroke -> {
			while (!stroke.edges.isEmpty() && clock - stroke.edges.getFirst().born >= Edge.LIFETIME) {
				stroke.edges.removeFirst();
			}
			return stroke.edges.isEmpty();
		});
		EYES.removeIf(eye -> clock - eye.born >= EyeOverlay.LIFETIME);
	}

	private static class Edge {
		static final double LIFETIME = 0.44;
		final Vec3 base;
		final Vec3 tip;
		final double born;
		final double distance;

		Edge(Vec3 base, Vec3 tip, double born, double distance) {
			this.base = base;
			this.tip = tip;
			this.born = born;
			this.distance = distance;
		}
	}

	private static class EyeOverlay {
		static final double LIFETIME = 0.54;
		final Vec3 center;
		final float halfWidth;
		final float halfHeight;
		final boolean blue;
		final double born;

		EyeOverlay(Vec3 center, float halfWidth, float halfHeight, boolean blue, double born) {
			this.center = center;
			this.halfWidth = halfWidth;
			this.halfHeight = halfHeight;
			this.blue = blue;
			this.born = born;
		}
	}

	private static class Spark {
		Vec3 position;
		Vec3 velocity;
		final float halfSize;
		final boolean inkFleck;
		final double born;
		final double lifetime;

		Spark(Vec3 position, Vec3 velocity, float halfSize, boolean inkFleck, double born, double lifetime) {
			this.position = position;
			this.velocity = velocity;
			this.halfSize = halfSize;
			this.inkFleck = inkFleck;
			this.born = born;
			this.lifetime = lifetime;
		}

		void step() {
			position = position.add(velocity);
			velocity = new Vec3(velocity.x * 0.90, velocity.y * 0.90 + 0.004, velocity.z * 0.90);
		}
	}

	private static class Stroke {
		LcAnimationSnapshot snapshot;
		final Window window;
		final ArrayDeque<Edge> edges = new ArrayDeque<>();
		LcTransform previousRoot;
		double previousTime;
		double previousClock;
		Edge before;
		Edge current;
		boolean closed;
		double nextEyeDistance = 0.45;
		double nextSparkDistance = 0.22;
		int eyesSpawned;
		int sparksSpawned;

		Stroke(LcAnimationSnapshot snapshot, Window window, LcTransform root, double time) {
			this.snapshot = snapshot;
			this.window = window;
			previousRoot = root;
			previousTime = time;
			previousClock = clock;
			closed = time > window.end;
		}

		void finish() {
			if (current != null && !closed) {
				advance(window.end, previousRoot);
			}
		}

		void advance(double time, LcTransform root) {
			if (closed || time < previousTime) {
				return;
			}
			double start = Math.max(window.start, previousTime);
			double end = Math.min(window.end, time);
			if (end >= start) {
				var clip = LcGeckoResources.visualClip(snapshot.content(), snapshot.animationName());
				var skeleton = LcGeckoResources.skeleton(snapshot.content());
				if (clip == null || skeleton == null || !skeleton.bones().containsKey(window.bone)) {
					return;
				}
				int steps = Math.max(2, (int) Math.ceil((end - start) * 100));
				for (int index = current == null ? -1 : 1; index <= steps; index++) {
					double sample = index < 0 ? start - 0.01 : start + (end - start) * index / steps;
					if (index > 0 && end == start) {
						break;
					}
					double weight = time == previousTime ? 1 : Math.clamp((sample - previousTime) / (time - previousTime), 0, 1);
					var pose = clip.sample(sample, name -> snapshot.parameters().getOrDefault(name, 0.0));
					var matrix = skeleton.anchorMatrix(pose, window.bone, null, previousRoot.interpolate(root, weight));
					var base = matrix.transformPosition(new Vector3d(0, 0, 0.10));
					var tip = matrix.transformPosition(new Vector3d(0, 0, 2.30));
					var edge = new Edge(new Vec3(base.x, base.y, base.z), new Vec3(tip.x, tip.y, tip.z), previousClock + weight * (clock - previousClock), 0);
					if (index < 0) {
						before = edge;
					} else if (current == null) {
						current = edge;
						edges.add(edge);
						VISIBLE.add(this);
						var clientLevel = Minecraft.getInstance().level;
						if (clientLevel != null) {
							var defId = snapshot.definitionId();
							boolean heavySwing = defId.equals(MIMICRY_HEAVY.id()) || defId.equals(MIMICRY_HEAVY_LEFT.id())
									|| defId.equals(MIMICRY_COUNTER.id()) || defId.equals(MIMICRY_COUNTER_LEFT.id());
							MimicryCombatEffects.playSwingSound(clientLevel, edge.tip, heavySwing);
						}
					} else {
						append(edge);
					}
				}
			}
			closed = time >= window.end;
			previousTime = time;
			previousRoot = root;
			previousClock = clock;
		}

		void append(Edge next) {
			var last = current;
			if (edges.isEmpty()) {
				VISIBLE.add(this);
			}
			for (int step = 1; step <= 4; step++) {
				double weight = step / 4.0;
				var base = curve(before.base, current.base, next.base, weight);
				var tip = curve(before.tip, current.tip, next.tip, weight);
				double length = (last.base.distanceTo(base) + last.tip.distanceTo(tip)) * 0.5;
				var prevEdge = last;
				last = new Edge(base, tip, current.born + weight * (next.born - current.born), last.distance + length);
				edges.add(last);
				trySpawnEye(last);
				trySpawnSpark(prevEdge, last);
			}
			before = current;
			current = last;
		}

		private void trySpawnEye(Edge next) {
			if (!SPAWN_TRAIL_EYES || next.distance < nextEyeDistance) {
				return;
			}
			// 严格沿刀光中心路径按固定弧长间隔生成，不设数量上限，全局最小间距防重叠
			var center = next.base.lerp(next.tip, 0.50);
			for (var existing : EYES) {
				if (existing.center.distanceToSqr(center) < EYE_MIN_SEPARATION_SQR) {
					nextEyeDistance = next.distance + 0.30;
					return;
				}
			}

			float halfW = switch (eyesSpawned % 3) {
				case 1 -> 0.50F;
				case 2 -> 0.44F;
				default -> 0.46F;
			};
			float halfH = halfW * 0.40F;
			boolean blue = (eyesSpawned % 2) == 1;
			EYES.add(new EyeOverlay(center, halfW, halfH, blue, next.born));
			eyesSpawned++;
			nextEyeDistance = next.distance + EYE_SPAWN_INTERVAL;
		}

		private void trySpawnSpark(Edge prev, Edge next) {
			if (next.distance < nextSparkDistance) {
				return;
			}
			var level = Minecraft.getInstance().level;
			if (level == null) {
				return;
			}
			var random = level.getRandom();
			var pos = next.base.lerp(next.tip, 0.45 + random.nextDouble() * 0.55);
			var tangent = next.tip.subtract(prev.tip);
			var dir = tangent.lengthSqr() > 1.0e-5 ? tangent.normalize() : new Vec3(0.0, 1.0, 0.0);
			var jitter = new Vec3(
					(random.nextDouble() - 0.5) * 0.14,
					(random.nextDouble() - 0.35) * 0.10,
					(random.nextDouble() - 0.5) * 0.14
			);
			var vel = dir.scale(0.06 + random.nextDouble() * 0.10).add(jitter);
			boolean inkFleck = (sparksSpawned % 3) == 0;
			float size = inkFleck ? (0.065F + random.nextFloat() * 0.05F) : (0.095F + random.nextFloat() * 0.075F);
			double life = 0.36 + random.nextDouble() * 0.22;
			if (SPARKS.size() >= MAX_TOTAL_SPARKS) {
				SPARKS.removeFirst();
			}
			SPARKS.add(new Spark(pos, vel, size, inkFleck, next.born, life));
			sparksSpawned++;
			nextSparkDistance = next.distance + SPARK_SPAWN_INTERVAL;
		}

		static Vec3 curve(Vec3 before, Vec3 from, Vec3 to, double weight) {
			double length = from.distanceTo(to);
			var first = from.add(to.subtract(before).normalize().scale(length / 3));
			var second = to.lerp(from, 1.0 / 3);
			return from.lerp(first, weight).lerp(first.lerp(second, weight), weight)
					.lerp(first.lerp(second, weight).lerp(second.lerp(to, weight), weight), weight);
		}
	}

	public static void render(@Nullable Matrix4fc view) {
		if (IrisRenderBridge.shadowPass()) {
			return;
		}
		// Pass 1：边狱公司风格手绘炭墨血斩世界条带（不含眼睛）
		if (!VISIBLE.isEmpty()) {
			draw(view, STRIP, output -> {
				for (var stroke : VISIBLE) {
					if (stroke.edges.size() < 2) {
						continue;
					}
					double firstDist = stroke.edges.getFirst().distance;
					double span = Math.max(stroke.edges.getLast().distance - firstDist, 0.35);
					float strokeAge = (float) Math.clamp((clock - stroke.edges.getLast().born) / Edge.LIFETIME, 0.0, 1.0);
					Edge previous = null;
					for (var edge : stroke.edges) {
						if (previous != null) {
							float u0 = (float) Math.clamp((previous.distance - firstDist) / span, 0.0, 1.0);
							float u1 = (float) Math.clamp((edge.distance - firstDist) / span, 0.0, 1.0);
							ribbonVertex(output, previous, false, u0, strokeAge);
							ribbonVertex(output, previous, true, u0, strokeAge);
							ribbonVertex(output, edge, true, u1, strokeAge);
							ribbonVertex(output, edge, false, u1, strokeAge);
						}
						previous = edge;
					}
				}
			});
		}
		// Pass 3：随挥砍轨迹飘散的亮红血火星与炭黑墨点
		if (!SPARKS.isEmpty()) {
			var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
			var camRot = new Quaternionf(cam.rotation());
			var camRight = new Vec3(camRot.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
			var camUp = new Vec3(camRot.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
			draw(view, SPARK, output -> {
				for (var spark : SPARKS) {
					emitSpark(output, spark, camRight, camUp);
				}
			});
		}
		// Pass 2：独立朝向相机（Billboard）边狱公司风格拟态大眼覆盖层（在刀光与火星之上绘制，防重叠、滞留一瞬再闭合）
		if (!EYES.isEmpty()) {
			var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
			var camRot = new Quaternionf(cam.rotation());
			var camRight = new Vec3(camRot.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
			var camUp = new Vec3(camRot.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
			draw(view, EYE, output -> {
				for (var eye : EYES) {
					emitEyeOverlay(output, eye, camRight, camUp);
				}
			});
		}
		if (MimicryCombatEffects.hasWorldBursts()) {
			draw(view, BURST, output -> MimicryCombatEffects.emitWorldBursts(output, camera, clock));
		}
		if (MimicryCombatEffects.hasNeedles()) {
			draw(view, NEEDLE, output -> MimicryCombatEffects.emitNeedles(output, camera, clock));
		}
	}

	private static void ribbonVertex(VertexConsumer output, Edge edge, boolean tip, float uNorm, float strokeAge) {
		var position = (tip ? edge.tip : edge.base).subtract(camera);
		float edgeAge = (float) Math.clamp((clock - edge.born) / Edge.LIFETIME, 0.0, 1.0);
		output.addVertex((float) position.x, (float) position.y, (float) position.z)
				.setUv(uNorm, tip ? 0.0F : 1.0F)
				.setColor(edgeAge, strokeAge, 0.0F, 1.0F);
	}

	private static void emitSpark(VertexConsumer output, Spark spark, Vec3 camRight, Vec3 camUp) {
		float age = (float) Math.clamp((clock - spark.born) / spark.lifetime, 0.0, 1.0);
		if (age >= 0.995F) {
			return;
		}
		float alpha = 1.0F - Mth.clamp((age - 0.45F) / 0.55F, 0.0F, 1.0F);
		float scale = Mth.lerp(age, 1.0F, 0.45F);
		var center = spark.position.subtract(camera);
		var right = camRight.scale(spark.halfSize * scale);
		var up = camUp.scale(spark.halfSize * scale);
		float u0 = spark.inkFleck ? 0.50F : 0.00F;
		float u1 = spark.inkFleck ? 1.00F : 0.50F;

		var p0 = center.subtract(right).subtract(up);
		var p1 = center.add(right).subtract(up);
		var p2 = center.add(right).add(up);
		var p3 = center.subtract(right).add(up);

		output.addVertex((float) p0.x, (float) p0.y, (float) p0.z).setUv(u0, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p1.x, (float) p1.y, (float) p1.z).setUv(u1, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p2.x, (float) p2.y, (float) p2.z).setUv(u1, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p3.x, (float) p3.y, (float) p3.z).setUv(u0, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
	}

	private static void emitEyeOverlay(VertexConsumer output, EyeOverlay eye, Vec3 camRight, Vec3 camUp) {
		float age = (float) Math.clamp((clock - eye.born) / EyeOverlay.LIFETIME, 0.0, 1.0);
		if (age >= 0.995F) {
			return;
		}
		float openP = Mth.clamp(age / 0.18F, 0.0F, 1.0F);
		float snapOpen = openP * openP * (3.0F - 2.0F * openP);
		float overshoot = 1.0F + 0.10F * Mth.sin(Mth.clamp((openP - 0.45F) / 0.55F, 0.0F, 1.0F) * Mth.PI);
		float closeF = 1.0F - Mth.clamp((age - 0.74F) / 0.26F, 0.0F, 1.0F);
		float openScaleY = Math.max(0.05F, (0.14F + 0.86F * snapOpen * overshoot) * closeF);
		float alpha = Mth.clamp(openP / 0.10F, 0.0F, 1.0F) * closeF;
		if (alpha < 0.02F) {
			return;
		}

		var rel = eye.center.subtract(camera);
		var lift = rel.lengthSqr() > 1.0e-5 ? rel.normalize().scale(-0.03) : Vec3.ZERO;
		var center = rel.add(lift);
		var right = camRight.scale(eye.halfWidth);
		var up = camUp.scale(eye.halfHeight * openScaleY);

		float v0 = eye.blue ? 0.50F : 0.00F;
		float v1 = eye.blue ? 1.00F : 0.50F;

		var p0 = center.subtract(right).subtract(up);
		var p1 = center.add(right).subtract(up);
		var p2 = center.add(right).add(up);
		var p3 = center.subtract(right).add(up);

		output.addVertex((float) p0.x, (float) p0.y, (float) p0.z).setUv(0.0F, v1).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p1.x, (float) p1.y, (float) p1.z).setUv(1.0F, v1).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p2.x, (float) p2.y, (float) p2.z).setUv(1.0F, v0).setColor(1.0F, 1.0F, 1.0F, alpha);
		output.addVertex((float) p3.x, (float) p3.y, (float) p3.z).setUv(0.0F, v0).setColor(1.0F, 1.0F, 1.0F, alpha);
	}

	public static void renderForegroundBursts() {
		if (MimicryCombatEffects.hasForegroundBursts()) {
			draw(null, BURST, output -> MimicryCombatEffects.emitForegroundBursts(output, camera, clock));
		}
	}

	public static void clear() {
		ACTIVE.clear();
		VISIBLE.clear();
		EYES.clear();
		SPARKS.clear();
		clock = 0;
		charge = null;
	}

	private static void draw(@Nullable Matrix4fc view, RenderType[] types, Consumer<VertexConsumer> emit) {
		IrisRenderBridge.nativeDraw(() -> {
			var stack = RenderSystem.getModelViewStack();
			stack.pushMatrix();
			try {
				if (view != null) {
					stack.mul(view);
				}
				var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
				emit.accept(buffer);
				var mesh = buffer.build();
				if (mesh != null) {
					types[IrisRenderBridge.reverseDepth() ? 1 : 0].draw(mesh);
				}
			} finally {
				stack.popMatrix();
			}
		});
	}

	private static RenderType[] ribbonTypes(String name) {
		var types = new RenderType[2];
		for (int index = 0; index < types.length; index++) {
			String path = index == 0 ? name : name + "_reverse";
			var pipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
					.withLocation(Lobecorp.id("pipeline/" + path))
					.withVertexShader(Lobecorp.id("core/mimicry_trail"))
					.withFragmentShader(Lobecorp.id("core/mimicry_ribbon"))
					.withSampler("Sampler0")
					.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
					.withDepthStencilState(new DepthStencilState(index == 0 ? CompareOp.LESS_THAN_OR_EQUAL : CompareOp.GREATER_THAN_OR_EQUAL, false))
					.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
					.withCull(false)
					.build();
			var setup = RenderSetup.builder(pipeline)
					.withTexture("Sampler0", Lobecorp.id("textures/vfx/mimicry_slash_albedo.png"), () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
					.createRenderSetup();
			types[index] = RenderType.create(path, setup);
		}
		return types;
	}

	private static RenderType[] spriteTypes(String name, String texture) {
		var types = new RenderType[2];
		for (int index = 0; index < types.length; index++) {
			String path = index == 0 ? name : name + "_reverse";
			var pipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
					.withLocation(Lobecorp.id("pipeline/" + path))
					.withVertexShader(Lobecorp.id("core/mimicry_trail"))
					.withFragmentShader(Lobecorp.id("core/mimicry_sprite"))
					.withSampler("Sampler0")
					.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
					.withDepthStencilState(new DepthStencilState(index == 0 ? CompareOp.LESS_THAN_OR_EQUAL : CompareOp.GREATER_THAN_OR_EQUAL, false))
					.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
					.withCull(false)
					.build();
			var setup = RenderSetup.builder(pipeline)
					.withTexture("Sampler0", Lobecorp.id("textures/vfx/" + texture + ".png"), () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
					.createRenderSetup();
			types[index] = RenderType.create(path, setup);
		}
		return types;
	}
}
