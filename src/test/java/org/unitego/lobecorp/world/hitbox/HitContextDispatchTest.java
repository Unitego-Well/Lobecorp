package org.unitego.lobecorp.world.hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.attachment.LcAnimationAnchor;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxBinding;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.hitbox.SphereSize;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class HitContextDispatchTest {
	@Test
	public void contactCopiesAreTargetLocalAndAnIndirectHitKeepsItsOwnSource() {
		var level = mock(ServerLevel.class);
		var first = mock(LivingEntity.class);
		var second = mock(LivingEntity.class);
		var template = new HitboxTemplate(new SphereSize(2), target -> true, context -> true, HitboxPurpose.MELEE);
		var instance = new HitboxInstance(template, level, Vec3.ZERO, 1);
		var source = new DamageSource(Holder.direct(new DamageType("hit_context_test", 0)));
		var firstPosition = new Vec3(1, 2, 3);
		var secondPosition = new Vec3(4, 5, 6);
		var firstFact = new SkillFact("contact", first, firstPosition,
				new HitboxEffectContext(level, instance, null, first, firstPosition));
		var secondContact = new HitboxEffectContext(level, instance, null, second, secondPosition);
		var firstSource = firstFact.damageSource(source);
		var secondSource = secondContact.damageSource(source);

		assertNotSame(firstSource, secondSource);
		assertEquals(firstPosition, DamageParticleHitContext.resolve(first, firstSource).position());
		assertEquals(secondPosition, DamageParticleHitContext.resolve(second, secondSource).position());
		assertTrue(DamageParticleHitContext.resolve(first, firstSource).melee());
		assertSame(source, new SkillFact("indirect", first, firstPosition).damageSource(source));
		assertNull(source.lobecorp$getHitboxMelee());
		assertNull(source.sourcePositionRaw());
	}

	@Test
	public void unsuccessfulSinkLeavesTargetEligibleForTheNextQuery() {
		var level = mock(ServerLevel.class);
		var target = target(level, 0);
		mockCandidates(level, List.of(target));
		var attempts = new AtomicInteger();
		var template = new HitboxTemplate(new SphereSize(2), candidate -> candidate == target,
				context -> attempts.incrementAndGet() == 2);
		var instance = new HitboxInstance(template, level, Vec3.ZERO, 5);
		instance.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		instance.setHitPolicy(new HitboxHitPolicy(HitboxHitMode.ONCE, 0, 1, 1));
		HitboxManager.processHits(instance);
		assertTrue(instance.canAttempt(target, 0));
		assertEquals(5, instance.remainingTicks());
		HitboxManager.processHits(instance);
		assertTrue(instance.reachedTotalMaximum());
		assertTrue(instance.isExhausted());
		assertEquals(1, instance.remainingTicks());
		assertEquals(2, attempts.get());
	}

	@Test
	public void earlierContactCanInvalidateNextCandidateInTheSameTick() {
		var level = mock(ServerLevel.class);
		var nearest = target(level, 0);
		var invalidated = target(level, 1);
		var farthest = target(level, 2);
		mockCandidates(level, List.of(farthest, invalidated, nearest));
		var eligible = new AtomicBoolean(true);
		var visited = new ArrayList<Entity>();
		var template = new HitboxTemplate(new SphereSize(4), candidate -> candidate != invalidated || eligible.get(),
				context -> {
					visited.add(context.target());
					if (context.target() == nearest) {
						eligible.set(false);
					}
					return true;
				});
		var instance = new HitboxInstance(template, level, Vec3.ZERO, 5);
		instance.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		HitboxManager.processHits(instance);

		assertEquals(List.of(nearest, farthest), visited);
		assertTrue(instance.canAttempt(invalidated, 0));
		assertFalse(instance.canAttempt(farthest, 0));
	}

	@Test
	public void trailingWindowSamplesRemainActiveForTheTickThatCrossesTheEnd() {
		var level = mock(ServerLevel.class);
		var target = target(level, 0);
		mockCandidates(level, List.of(target));
		var hits = new AtomicInteger();
		var template = new HitboxTemplate(new SphereSize(2), candidate -> true, context -> hits.incrementAndGet() > 0);
		var instance = new HitboxInstance(template, level, new Vec3(10, 0, 0), 5);
		instance.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		var animation = mock(LcAnimationInstance.class);
		var owner = mock(ILcTransformTarget.class);
		var spatial = mock(LcAttachmentBinding.class);
		var pose = LcSkeletalPose.empty();
		when(animation.ownerTarget()).thenReturn(owner);
		when(owner.isAvailable()).thenReturn(true);
		when(animation.timeSeconds()).thenReturn(0.10, 0.15, 0.20);
		when(animation.samplePose(anyDouble())).thenReturn(pose);
		when(animation.anchorMatrix(pose, "hand", null)).thenAnswer(call -> new Matrix4d());
		when(spatial.anchor()).thenReturn(LcAnimationAnchor.bone(animation, "hand", LcTransform.identity()));
		var binding = new AnimationHitboxBinding(animation, instance, spatial, 0.05, 0.125);
		binding.setTrajectorySamples(2);

		binding.update();
		assertTrue(instance.prepareWindow());
		assertEquals(2, instance.sampledSweep().size());
		HitboxManager.processHits(instance);
		assertEquals(1, hits.get());

		binding.update();
		assertFalse(instance.prepareWindow());
		assertTrue(instance.sampledSweep().isEmpty());
	}

	private static LivingEntity target(ServerLevel level, int offset) {
		var target = mock(LivingEntity.class);
		target.setBoundingBox(new AABB(offset, 0, 0, offset + 1, 1, 1));
		when(target.level()).thenReturn(level);
		when(target.getUUID()).thenReturn(UUID.randomUUID());
		return target;
	}

	private static void mockCandidates(ServerLevel level, List<Entity> candidates) {
		when(level.getEntities(isNull(Entity.class), any(AABB.class), any())).thenAnswer(call -> new ArrayList<>(candidates));
	}
}
