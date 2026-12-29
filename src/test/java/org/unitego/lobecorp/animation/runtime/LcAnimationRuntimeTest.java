package org.unitego.lobecorp.animation.runtime;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.unitego.lobecorp.animation.definition.LcAnimationBehaviorKey;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.resource.LcAnimationResources;
import org.unitego.lobecorp.animation.runtime.LcAnimationTestFixture.State;
import org.unitego.lobecorp.attachment.LcAnchorReference;
import org.unitego.lobecorp.attachment.LcAttachmentSnapshot;
import org.unitego.lobecorp.network.tc.animation.LcAnimationStatePayload;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Isolated
public class LcAnimationRuntimeTest {
	private static final double TOLERANCE = 1.0e-6;
	private LcAnimationTestFixture fixture;

	@BeforeEach
	public void prepare() {
		fixture = new LcAnimationTestFixture();
	}

	@AfterEach
	public void cleanup() {
		if (fixture != null) {
			fixture.close();
		}
	}

	private static double position(LcAnimationInstance instance) {
		return instance.ownerTarget().transform().position().z;
	}

	@Test
	public void nestedFixtureRestoresPreviouslyPublishedResources() {
		var previous = LcAnimationResources.current();
		var id = Identifier.parse("lobecorp:runtime_contract_test");
		var initial = previous.resolve(id, id);
		assertNotNull(initial.preparedModel());
		assertNotNull(initial.preparedSkeleton());
		assertTrue(initial.preparedClips().clips().get("test").looping());
		try (var nested = new LcAnimationTestFixture(false)) {
			assertNotSame(fixture.level(), nested.level());
			assertFalse(LcAnimationResources.current().resolve(id, id).preparedClips().clips().get("test").looping());
		}
		assertSame(previous, LcAnimationResources.current());
		assertSame(initial, previous.resolve(id, id));
	}

	@Test
	public void heldSourcesRoundTripThroughFullAndDeltaIncludingRetirement() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var playback = fixture.play(fixture.definition(key).build());
		var item = Items.STICK;
		var left = new LcHeldItemTrack(HumanoidArm.LEFT, item, UUID.randomUUID());
		var right = new LcHeldItemTrack(HumanoidArm.RIGHT, item, null);
		playback.setItemTracks(Set.of(left, right));
		var first = playback.snapshot();
		var replacement = new LcHeldItemTrack(HumanoidArm.LEFT, item, UUID.randomUUID());
		playback.setItemTracks(Set.of(replacement));
		var next = playback.snapshot();
		var delta = LcAnimationStatePayload.delta(next, first);
		assertNotNull(delta);
		assertFalse(delta.full());
		var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			LcAnimationStatePayload.STREAM_CODEC.encode(buffer, LcAnimationStatePayload.of(first));
			LcAnimationStatePayload.STREAM_CODEC.encode(buffer, delta);
			var full = LcAnimationStatePayload.STREAM_CODEC.decode(buffer);
			assertEquals(first.content().modelId(), full.modelId());
			assertEquals(first.content().animationId(), full.animationId());
			assertEquals(Set.of(left, right), full.snapshot(first.content()).itemTracks());
			var decoded = LcAnimationStatePayload.STREAM_CODEC.decode(buffer);
			assertEquals(first.content().animationId(), decoded.merge(full).animationId());
			assertEquals(Set.of(replacement), decoded.merge(full).snapshot(next.content()).itemTracks());
			assertFalse(buffer.isReadable());
		} finally {
			buffer.release();
		}
		assertNull(LcAnimationStatePayload.delta(next.atServerTick(3), next));
		playback.retireVisual();
		playback.stop();
		playback.setItemTracks(Set.of(right));
		assertEquals(Set.of(replacement), playback.snapshot().atServerTick(3).itemTracks());
	}

	@Test
	public void trackingSamplesOnlyTheOwnerAndIncludesItsTerminalFrame() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key).build();
		var unrelated = fixture.play(definition);
		var entity = mock(Entity.class);
		when(entity.level()).thenReturn(fixture.level());
		when(entity.getId()).thenReturn(17);
		when(entity.getDeltaMovement()).thenReturn(Vec3.ZERO);
		when(entity.position()).thenReturn(Vec3.ZERO);
		var reference = new LcAnimationDefinitionRef(Identifier.parse("lobecorp:test_tracked_owner"), () -> definition);
		var owned = LcServerAnimations.play(entity, reference);
		assertNotNull(owned);
		var initial = owned.snapshot();
		assertTrue(initial.entityTransform());
		when(entity.position()).thenReturn(new Vec3(2, 0, 0));
		var moved = owned.snapshot();
		assertNull(LcAnimationStatePayload.delta(moved, initial));
		var state = unrelated.behavior(key);
		int reads = state.reads();
		assertEquals(owned.id(), LcServerAnimations.snapshots(entity).getFirst().instanceId());
		assertEquals(reads, state.reads());
		owned.stop();
		fixture.tick();
		reads = state.reads();
		var tail = LcServerAnimations.snapshots(entity).getFirst();
		assertTrue(tail.stopped());
		var terminal = LcAnimationStatePayload.delta(tail, moved);
		assertNotNull(terminal);
		assertEquals(tail.worldTransform(), terminal.merge(LcAnimationStatePayload.of(initial)).worldTransform());
		assertEquals(owned.id(), tail.instanceId());
		assertEquals(fixture.level().getGameTime(), tail.serverTick());
		assertEquals(reads, state.reads());
		LcServerAnimations.clear(entity);
		assertTrue(LcServerAnimations.snapshots(entity).isEmpty());
	}

	@Test
	public void attachmentSyncIgnoresDerivedMotionButKeepsWorldMotionAndAnchorChanges() {
		var id = UUID.randomUUID();
		var entity = new LcAnchorReference(LcAnchorReference.Kind.ENTITY, UUID.randomUUID(), 17, null, null);
		var world = new LcAnchorReference(LcAnchorReference.Kind.WORLD, null, 0, null, null);
		var identity = LcTransform.identity();
		var moved = new LcTransform(new Vec3(2, 0, 0), identity.rotation(), identity.scale());
		var initial = new LcAttachmentSnapshot(id, entity, identity, identity, null, 0, false, identity);
		var derivedMove = new LcAttachmentSnapshot(id, entity, identity, moved, null, 0, false, identity);
		var switched = new LcAttachmentSnapshot(id, world, identity, moved, null, 1, true, identity);
		var worldMove = new LcAttachmentSnapshot(id, world, identity, identity, null, 1, true, identity);
		assertTrue(derivedMove.sameVisualState(initial));
		assertFalse(switched.sameVisualState(derivedMove));
		assertFalse(worldMove.sameVisualState(switched));
	}

	@Test
	public void serverOwnedPoseSurvivesAnOverrideDeltaAndCanBeCleared() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var initial = fixture.play(fixture.definition(key).build()).snapshot();
		var override = LcSkeletalPose.empty().withEulerRotation("right_arm", new Vec3(.5, 4, 0));
		var modified = initial.withPoseOverrides(override).atServerTick(1);
		var delta = LcAnimationStatePayload.delta(modified, initial);
		assertNotNull(delta);
		assertFalse(delta.full());

		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		var baseline = LcAnimationStatePayload.of(initial);
		try {
			LcAnimationStatePayload.STREAM_CODEC.encode(buffer, baseline);
			LcAnimationStatePayload.STREAM_CODEC.encode(buffer, delta);
			var decoded = LcAnimationStatePayload.STREAM_CODEC.decode(buffer);
			var merged = LcAnimationStatePayload.STREAM_CODEC.decode(buffer).merge(decoded);
			assertEquals(override, merged.snapshot(initial.content()).poseOverrides());
			assertNull(LcAnimationStatePayload.delta(modified.atServerTick(2), modified));
			var cleared = LcAnimationStatePayload.delta(modified.withPoseOverrides(LcSkeletalPose.empty()), modified);
			assertNotNull(cleared);
			assertTrue(cleared.merge(merged).snapshot(initial.content()).poseOverrides().bones().isEmpty());
		} finally {
			buffer.release();
		}
	}

	@Test
	public void firstQueryAndTimedActionUseTheSamePlaybackState() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key)
				.at(0.05, instance -> {
					var state = instance.behavior(key);
					state.action();
					state.setAmplitude(2);
					instance.rebasePose();
				})
				.build();
		var first = fixture.play(definition);
		var second = fixture.play(definition);
		var firstState = first.behavior(key);
		var secondState = second.behavior(key);

		assertNotSame(firstState, secondState);
		assertTrue(firstState.readsBeforeStart() > 0);
		assertEquals(1, firstState.starts());
		first.seek(0.1);
		fixture.tick();

		assertEquals(0, firstState.actions());
		assertEquals(1, secondState.actions());
		assertEquals(1, first.snapshot().parameters().get(LcAnimationTestFixture.QUERY), TOLERANCE);
		assertEquals(2, second.snapshot().parameters().get(LcAnimationTestFixture.QUERY), TOLERANCE);
	}

	@Test
	public void rebasingStateChangesOnlyFutureRootMotion() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		fixture.tick();
		assertEquals(0.05, position(instance), TOLERANCE);

		instance.behavior(key).queueAmplitude(2);
		long revision = instance.timelineRevision();
		fixture.tick();
		assertEquals(0.15, position(instance), TOLERANCE);
		assertEquals(0.1, instance.timeSeconds(), TOLERANCE);
		assertEquals(revision, instance.timelineRevision());

		instance.behavior(key).setAmplitude(3);
		instance.rebasePose();
		assertEquals(0.15, position(instance), TOLERANCE);
		assertEquals(0, instance.pose().get("root").position().z, TOLERANCE);
		fixture.tick();
		assertEquals(0.3, position(instance), TOLERANCE);
		assertEquals(1, instance.behavior(key).zeroActions());
	}

	@Test
	public void pausedAndZeroSpeedRebasesDoNotMoveTheTarget() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		fixture.tick();
		instance.setPaused(true);
		instance.behavior(key).setAmplitude(4);
		instance.rebasePose();
		fixture.tick();
		assertEquals(0.05, position(instance), TOLERANCE);
		assertEquals(0.05, instance.timeSeconds(), TOLERANCE);

		instance.setPaused(false);
		instance.setSpeed(0);
		instance.behavior(key).setAmplitude(2);
		instance.rebasePose();
		fixture.tick();
		assertEquals(0.05, position(instance), TOLERANCE);
		instance.setSpeed(1);
		fixture.tick();
		assertEquals(0.15, position(instance), TOLERANCE);
	}

	@Test
	public void crossingALoopUsesTheRebasedStateForBothEndpoints() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key)
				.at(0.05, playback -> playback.behavior(key).action())
				.build());
		instance.seek(0.98);
		instance.behavior(key).queueAmplitude(2);
		long revision = instance.timelineRevision();
		fixture.tick();

		assertEquals(1.03, instance.timeSeconds(), TOLERANCE);
		assertEquals(0.1, position(instance), TOLERANCE);
		assertEquals(1, instance.loopCycle());
		assertEquals(revision, instance.timelineRevision());
		assertEquals(0, instance.behavior(key).actions());
		fixture.tick();
		assertEquals(0.2, position(instance), TOLERANCE);
		assertEquals(1, instance.behavior(key).actions());
	}

	@Test
	public void startupStateIsRebasedAndSeekingStillStartsLaterBehaviors() {
		var firstKey = new LcAnimationBehaviorKey<>(State.class,
				() -> new State().startAmplitude(2).startTime(0.4));
		var secondKey = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(firstKey).behavior(secondKey).build());

		assertEquals(1, instance.behavior(firstKey).starts());
		assertEquals(1, instance.behavior(secondKey).starts());
		assertEquals(0, instance.behavior(firstKey).zeroActions());
		assertEquals(0.4, instance.timeSeconds(), TOLERANCE);
		assertEquals(0, position(instance), TOLERANCE);
		fixture.tick();
		assertEquals(0.1, position(instance), TOLERANCE);
	}

	@Test
	public void failedRebaseKeepsThePreviousPoseUntilTheCallerRestoresState() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		fixture.tick();
		var pose = instance.pose();
		long revision = instance.timelineRevision();
		instance.behavior(key).setInvalid(true);

		assertThrows(IllegalStateException.class, instance::rebasePose);
		assertSame(pose, instance.pose());
		assertEquals(0.05, position(instance), TOLERANCE);
		assertEquals(0.05, instance.timeSeconds(), TOLERANCE);
		assertEquals(revision, instance.timelineRevision());
		instance.behavior(key).setInvalid(false);
		fixture.tick();
		assertEquals(0.1, position(instance), TOLERANCE);
	}

	@Test
	public void failedParameterUpdateRestoresParametersAndPose() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key)
				.query(LcAnimationTestFixture.QUERY, context -> {
					if (context.get("v.invalid") > 0) {
						throw new IllegalStateException("Invalid animation test parameter");
					}

					return context.instance().behavior(key).amplitude();
				})
				.build();
		var instance = fixture.play(definition);
		var pose = instance.pose();
		var parameters = instance.parameters();

		assertDoesNotThrow(() -> instance.setParameter("invalid", 1));
		assertEquals(parameters, instance.parameters());
		assertSame(pose, instance.pose());
		assertFalse(instance.isStopped());
		fixture.tick();
		assertEquals(0.05, position(instance), TOLERANCE);
	}

	@Test
	public void failedTickRebaseDoesNotEscapeOrStopAnotherPlayback() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key).build();
		var failing = fixture.play(definition);
		var healthy = fixture.play(definition);
		failing.behavior(key).failOnNextTick();

		assertDoesNotThrow(fixture::tick);
		assertEquals(LcAnimationTermination.UNAVAILABLE, failing.termination());
		assertEquals(1, failing.behavior(key).stops());
		assertEquals(0.05, position(healthy), TOLERANCE);
		int reads = failing.behavior(key).reads();
		assertEquals(List.of(healthy.id()), LcServerAnimations.snapshots(fixture.level()).stream()
				.map(LcAnimationSnapshot::instanceId)
				.toList());
		assertEquals(reads, failing.behavior(key).reads());
		assertFalse(fixture.play(definition, failing.ownerTarget()).isStopped());
	}

	@Test
	public void activeSnapshotFailureIsRemovedWithoutAffectingOtherSnapshots() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key).build();
		var failing = fixture.play(definition);
		var healthy = fixture.play(definition);
		failing.behavior(key).setInvalid(true);

		var snapshots = assertDoesNotThrow(() -> LcServerAnimations.snapshots(fixture.level()));
		assertEquals(List.of(healthy.id()), snapshots.stream().map(LcAnimationSnapshot::instanceId).toList());
		assertEquals(LcAnimationTermination.UNAVAILABLE, failing.termination());
		assertEquals(1, failing.behavior(key).stops());
		int reads = failing.behavior(key).reads();
		assertDoesNotThrow(fixture::tick);
		assertEquals(reads, failing.behavior(key).reads());
	}

	@Test
	public void failedSoftStopSnapshotIsNotRetried() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		instance.behavior(key).setInvalid(true);
		instance.stop();

		assertTrue(assertDoesNotThrow(() -> LcServerAnimations.snapshots(fixture.level())).isEmpty());
		int reads = instance.behavior(key).reads();
		assertDoesNotThrow(fixture::tick);
		assertTrue(LcServerAnimations.snapshots(fixture.level()).isEmpty());
		assertEquals(reads, instance.behavior(key).reads());
		assertEquals(1, instance.behavior(key).stops());
	}

	@Test
	public void failedSoftStopDuringFinishTickDoesNotInterruptAnotherPlayback() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var definition = fixture.definition(key).build();
		var failing = fixture.play(definition);
		var healthy = fixture.play(definition);
		failing.behavior(key).setInvalid(true);
		failing.stop();

		assertDoesNotThrow(fixture::tick);
		assertEquals(0.05, position(healthy), TOLERANCE);
		assertEquals(List.of(healthy.id()), LcServerAnimations.snapshots(fixture.level()).stream()
				.map(LcAnimationSnapshot::instanceId)
				.toList());
		int reads = failing.behavior(key).reads();
		assertDoesNotThrow(fixture::tick);
		assertEquals(reads, failing.behavior(key).reads());
		assertEquals(1, failing.behavior(key).stops());
	}

	@Test
	public void hardStopDoesNotEvaluateQueriesInEitherSnapshotEntry() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		instance.behavior(key).setInvalid(true);
		instance.stop(LcAnimationTermination.UNAVAILABLE);
		int reads = instance.behavior(key).reads();

		assertTrue(LcServerAnimations.snapshots(fixture.level()).isEmpty());
		assertDoesNotThrow(fixture::tick);
		assertTrue(LcServerAnimations.snapshots(fixture.level()).isEmpty());
		assertEquals(reads, instance.behavior(key).reads());
	}

	@Test
	public void softStopKeepsFrozenParametersUntilItsFadeExpires() {
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		instance.stop();
		fixture.tick();
		int reads = instance.behavior(key).reads();
		instance.behavior(key).setInvalid(true);
		fixture.tick();

		var snapshots = assertDoesNotThrow(() -> LcServerAnimations.snapshots(fixture.level()));
		assertEquals(1, snapshots.size());
		assertEquals(LcAnimationTermination.STOPPED, snapshots.getFirst().termination());
		assertEquals(1, snapshots.getFirst().parameters().get(LcAnimationTestFixture.QUERY), TOLERANCE);
		assertEquals(2, snapshots.getFirst().serverTick());
		fixture.tick();
		fixture.tick();
		assertTrue(LcServerAnimations.snapshots(fixture.level()).isEmpty());
		assertEquals(reads, instance.behavior(key).reads());
	}

	@Test
	public void nonLoopingRootMotionStopsOnceAtTheLastFrame() {
		fixture.close();
		fixture = new LcAnimationTestFixture(false);
		var key = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(key).build());
		instance.seek(0.98);
		fixture.tick();

		assertEquals(1, instance.timeSeconds(), TOLERANCE);
		assertEquals(0.02, position(instance), TOLERANCE);
		assertFalse(instance.isStopped());
		fixture.tick();
		assertEquals(LcAnimationTermination.FINISHED, instance.termination());
		assertEquals(0.02, position(instance), TOLERANCE);
		assertEquals(1, instance.behavior(key).stops());
		fixture.tick();
		assertEquals(1, instance.behavior(key).stops());
	}

	@Test
	public void failedStartupCleansOnlyBehaviorsThatEnteredStartup() {
		var firstKey = new LcAnimationBehaviorKey<>(State.class, () -> new State().failOnStart());
		var secondKey = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(firstKey).behavior(secondKey).build());

		assertTrue(instance.isStopped());
		assertEquals(1, instance.behavior(firstKey).starts());
		assertEquals(1, instance.behavior(firstKey).stops());
		assertEquals(0, instance.behavior(secondKey).starts());
		assertEquals(0, instance.behavior(secondKey).stops());
		assertTrue(LcServerAnimations.snapshots(fixture.level()).isEmpty());
	}

	@Test
	public void stoppingDuringStartupCleansTheCurrentBehaviorOnce() {
		var firstKey = new LcAnimationBehaviorKey<>(State.class, () -> new State().stopOnStart());
		var secondKey = new LcAnimationBehaviorKey<>(State.class, State::new);
		var instance = fixture.play(fixture.definition(firstKey).behavior(secondKey).build());
		instance.stop();

		assertEquals(1, instance.behavior(firstKey).starts());
		assertEquals(1, instance.behavior(firstKey).stops());
		assertEquals(0, instance.behavior(secondKey).starts());
		assertEquals(0, instance.behavior(secondKey).stops());
		assertEquals(0, instance.behavior(firstKey).zeroActions());
	}
}
