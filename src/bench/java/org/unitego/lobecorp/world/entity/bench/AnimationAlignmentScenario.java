package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.joml.Matrix4d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.bench.GeckoEvaluationFixtures;
import org.unitego.lobecorp.animation.bench.GeckoNativeEvaluationProbe;
import org.unitego.lobecorp.animation.runtime.LcAnimationClock;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.hitbox.AnimationHitboxes;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.attachment.adapter.EntityAnimationTarget;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.seedoflight.api.animation.player.LcPlayerItemTransform;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.seedoflight.api.hitbox.BoxSize;
import org.unitego.seedoflight.api.hitbox.HitboxGeometry;
import org.unitego.seedoflight.api.transform.LcTransform;

public class AnimationAlignmentScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.animation-alignment";
	private int checks;
	private double maximumMatrixError;
	private double maximumDecompositionError;
	private boolean forcedChunk;

	@Override
	public void setup(BenchServerContext context) throws Exception {
		for (var fixture : GeckoEvaluationFixtures.load()) {
			var clip = LcAnimationClip.parse(fixture.animation(), fixture.clip());
			if (fixture.id().equals("probe/hold")) {
				require(clip.holdsLastFrame() && !clip.looping(), "hold is not play-once or loop");
			}
			var skeleton = LcSkeleton.parse(fixture.model());
			for (double seconds : fixture.times()) {
				double time = clip.looping() && clip.durationSeconds() > 0 ? seconds % clip.durationSeconds()
						: Math.min(seconds, clip.durationSeconds());
				var pose = clip.sample(time, GeckoEvaluationFixtures.queries(time));
				require(GeckoEvaluationFixtures.error(GeckoEvaluationFixtures.flatten(pose, skeleton),
								GeckoEvaluationFixtures.flatten(GeckoNativeEvaluationProbe.sample(fixture, seconds), skeleton)) < .00001,
						"native sample " + fixture.id());
			}
			for (double time : new double[]{0, .125, .375}) {
				var pose = clip.sample(time, GeckoEvaluationFixtures.queries(time));
				for (var entry : GeckoNativeEvaluationProbe.boneMatrices(fixture, time).entrySet()) {
					var actual = skeleton.boneMatrix(pose, entry.getKey(), LcTransform.identity());
					maximumDecompositionError = Math.max(maximumDecompositionError,
							matrixError(actual, skeleton.boneTransform(pose, entry.getKey(), LcTransform.identity()).matrix()));
					double error = matrixError(actual, new Matrix4d().set(entry.getValue()));
					maximumMatrixError = Math.max(maximumMatrixError, error);
					require(error < .0001, "native bone matrix " + fixture.id() + "/" + entry.getKey() + " error=" + error);
				}
			}
			if (skeleton.bones().containsKey("right_item") && skeleton.bones().containsKey("right_arm")) {
				itemCoordinates(clip, skeleton);
			}
		}
		require(LcAnimationClock.sampleTime(.25, 10, 10.5, 1, false) == .275, "subtick clock");
		require(LcAnimationClock.sampleTime(.25, 10, 10.5, 1, true) == .25, "paused clock");
		require(LcAnimationClock.sampleTime(.25, 10, 10.5, 2, false) == .3, "speed clock");
		forcedChunk = context.level().getChunkSource().updateChunkForced(new ChunkPos(0, 0), true);
		context.level().getChunk(0, 0);
	}

	private void itemCoordinates(LcAnimationClip clip, LcSkeleton skeleton) {
		require(matrixError(LcPlayerItemTransform.correction(skeleton, LcSkeletalPose.empty(), "right_item", false).matrix(),
				new Matrix4d()) < .00001, "neutral item grip");
		var pose = clip.sample(.25, GeckoEvaluationFixtures.queries(.25));
		var empty = LcSkeletalPose.empty();
		var arm = skeleton.boneTransform(pose, "right_arm", LcTransform.identity()).matrix();
		if (Math.abs(arm.determinant()) < .000001) {
			return;
		}
		var item = skeleton.boneTransform(pose, "right_item", LcTransform.identity()).matrix();
		var bind = skeleton.boneTransform(empty, "right_arm", LcTransform.identity()).matrix().invert()
				.mul(skeleton.boneTransform(empty, "right_item", LcTransform.identity()).matrix());
		var basis = new Matrix4d().scaling(1, -1, -1);
		var rig = skeleton.playerRig();
		require(rig != null, "player rig section");
		var grip = rig.grip(false);
		var expected = new Matrix4d(basis).mul(new Matrix4d(arm).invert().mul(item).mul(bind.invert()))
				.mul(basis).mul(grip);
		var actual = new Matrix4d(grip)
				.mul(LcPlayerItemTransform.correction(skeleton, pose, "right_item", false).matrix());
		require(matrixError(actual, expected) < .0001, "item parent-space transform");
	}

	private void rootAndHitbox(BenchServerContext context) {
		var owner = FakePlayerFactory.getMinecraft(context.level());
		owner.setPos(8, 80, 8);
		owner.setXRot(0);
		owner.setYRot(0);
		owner.yBodyRot = 0;
		var target = new EntityAnimationTarget(owner, Set.of());
		var baseline = target.transform();
		owner.setXRot(75);
		require(matrixError(baseline.matrix(), target.transform().matrix()) == 0, "head pitch does not tilt body root");
		var animation = LcServerAnimations.play(owner, Lobecorp.id("equipment/life_for_a_daredevil/0"));
		require(animation != null && !animation.isStopped(), "animation created");
		animation.setAutomaticStop(false);
		var victim = EntityType.PIG.create(context.level(), EntitySpawnReason.COMMAND);
		require(victim != null, "victim created");
		victim.setNoAi(true);
		victim.setPos(8, 80, 8);
		require(context.level().addFreshEntity(victim), "victim spawn accepted");
		var hits = new int[]{0};
		var box = HitboxManager.create(new HitboxTemplate(new BoxSize(.4, .4, 1.6), entity -> entity == victim,
				hit -> {
					hits[0]++;
					return true;
				}), context.level(), owner.position(), 100);
		box.setSource(owner);
		var offset = new LcTransform(new Vec3(0, 0, .5), new Quaternionf(), new Vec3(1, 1, 1));
		var binding = AnimationHitboxes.bind(animation, box, "right_item", "right_item", offset, .3, .65);
		try {
			for (double time : new double[]{0, .25, .3, .5, .65, .7}) {
				animation.seek(time);
				LcAttachments.tick(context.level());
				binding.update();
				var expected = animation.locatorTransform("right_item", "right_item").compose(offset);
				require(box.position().distanceTo(expected.position()) < .00001, "hitbox anchor position");
				var axis = expected.rotation().transform(new Vector3f(0, 0, 1));
				var boxAxis = HitboxGeometry.rotate(new Vec3(0, 0, 1), box.rotation().x, box.rotation().y, box.rotation().z);
				require(boxAxis.distanceTo(new Vec3(axis.x, axis.y, axis.z)) < .00001, "hitbox axis");
				require(box.isActive() == (time >= .3 && time < .65), "damage window " + time);
				victim.setPos(box.position().subtract(0, victim.getBbHeight() / 2, 0));
				require(HitboxGeometry.intersects(box.pose(), victim.getBoundingBox()), "victim overlaps test box");
				require(context.level().getEntities(owner, HitboxGeometry.boundingBox(box.pose()), entity -> entity == victim).size() == 1,
						"victim is queryable in loaded chunk");
				HitboxManager.tick(context.level());
				require(hits[0] == (time < .3 ? 0 : 1), "damage only in window and once: time=" + time + ", hits=" + hits[0]);
			}
		} finally {
			binding.close();
			animation.stop();
			victim.discard();
			owner.setXRot(0);
		}
		require(box.isRemoved(), "hitbox removed on close");
	}

	private static double matrixError(Matrix4d first, Matrix4d second) {
		var left = first.get(new double[16]);
		var right = second.get(new double[16]);
		double error = 0;
		for (int index = 0; index < 16; index++) {
			error = Math.max(error, Math.abs(left[index] - right[index]));
		}
		return error;
	}

	private void require(boolean condition, String detail) {
		if (!condition) {
			throw new AssertionError(detail);
		}
		checks++;
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return context.level().areEntitiesActuallyLoadedAndTicking(new ChunkPos(0, 0))
				? BenchStepResult.COMPLETE : BenchStepResult.CONTINUE;
	}

	@Override
	public BenchStepResult warmup(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult measure(BenchServerContext context) {
		rootAndHitbox(context);
		return BenchStepResult.COMPLETE;
	}

	@Override
	public void verify(BenchServerContext context) throws Exception {
		GeckoEvaluationFixtures.save("alignment.json", Map.of("checks", checks, "maximumMatrixError", maximumMatrixError,
				"maximumDecompositionError", maximumDecompositionError));
		Lobecorp.LOGGER.info("Animation coordinate alignment checks passed: {}, maximum native matrix difference {}", checks, maximumMatrixError);
	}

	@Override
	public void teardown(BenchServerContext context) {
		if (forcedChunk) {
			context.level().getChunkSource().updateChunkForced(new ChunkPos(0, 0), false);
		}
	}
}
