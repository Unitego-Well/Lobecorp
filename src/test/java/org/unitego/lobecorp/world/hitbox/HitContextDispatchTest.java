package org.unitego.lobecorp.world.hitbox;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
		var target = mock(LivingEntity.class);
		target.setBoundingBox(new AABB(0, 0, 0, 1, 1, 1));
		when(target.level()).thenReturn(level);
		when(target.getUUID()).thenReturn(UUID.randomUUID());
		when(level.getEntities(isNull(Entity.class), any(AABB.class), any())).thenAnswer(call -> new ArrayList<>(List.of(target)));
		var attempts = new AtomicInteger();
		var template = new HitboxTemplate(new SphereSize(2), candidate -> candidate == target,
				context -> attempts.incrementAndGet() == 2);
		var instance = new HitboxInstance(template, level, Vec3.ZERO, 1);
		instance.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		instance.setHitPolicy(new HitboxHitPolicy(HitboxHitMode.ONCE, 0, 1, 1));
		HitboxManager.processHits(instance);
		assertTrue(instance.canAttempt(target, 0));
		HitboxManager.processHits(instance);
		assertTrue(instance.reachedTotalMaximum());
		assertEquals(2, attempts.get());
	}
}
