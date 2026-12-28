package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.nbt.CompoundTag;
import org.unitego.seedoflight.api.combat.PanicTypes;
import org.unitego.seedoflight.api.combat.SoulTypes;
import org.unitego.seedoflight.api.combat.CombatAttachments;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.DamageFlash;
import org.unitego.seedoflight.api.combat.SoulType;
import org.unitego.seedoflight.api.combat.CombatAttachments.Balances;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.withSettings;
import static org.mockito.Mockito.when;

public class SoulTypeTest {
	@Test
	public void penaltyTracksCurrentSoulAndPartialRecovery() {
		var type = new SoulType(0.1, -1);
		assertEquals(0, type.healthPenaltyRatio(20, 20), 1e-9);
		assertEquals(0.05, type.healthPenaltyRatio(10, 20), 1e-9);
		assertEquals(0.025, type.healthPenaltyRatio(15, 20), 1e-9);
		assertEquals(0.1, type.healthPenaltyRatio(0, 20), 1e-9);
		assertEquals(0, type.healthPenaltyRatio(20, 20), 1e-9);
	}

	@Test
	public void penaltyUsesAssignedCoefficientAndCurrentMaximum() {
		var type = new SoulType(0.5, 0);
		assertEquals(0.25, type.healthPenaltyRatio(10, 20), 1e-9);
		assertEquals(0.25, type.healthPenaltyRatio(20, 40), 1e-9);
		assertEquals(0.5, type.healthPenaltyRatio(0, 20), 1e-9);
		assertEquals(0, type.healthPenaltyRatio(0, 0), 1e-9);
	}

	@Test
	public void overflowUsesSoulCapacityAndEffectiveHealth() {
		assertEquals(12.5F, CombatResources.compensation(5, 20, 50));
		assertEquals(25.0F, CombatResources.compensation(5, 20, 100));
		assertEquals(20.0F, CombatResources.compensation(8, 20, 50));
		assertEquals(0, CombatResources.compensation(0, 20, 50));
		assertEquals(0, CombatResources.compensation(8, 0, 50));
	}

	@Test
	public void postSettlementDeductsSoulOnceAndIgnoresDamageFromItsResourceEvent() {
		var result = settle(3, 20, 8, 4);
		assertEquals(0, result.soul);
		assertEquals(46, result.health);
		assertEquals(10, result.capLoss);
		assertEquals(List.of(12.5F), result.compensation);
	}

	@Test
	public void postSettlementSkipsCompensationAtExactDepletionZeroCapacityOrDeath() {
		var exact = settle(3, 20, 3, 0);
		assertEquals(0, exact.soul);
		assertEquals(List.of(), exact.compensation);
		assertEquals(List.of(), settle(0, 0, 8, 0).compensation);
		assertEquals(List.of(), settle(3, 20, 8, 50).compensation);
	}

	private static Settlement settle(float current, float maximum, float damage, float nestedDamage) {
		var settings = withSettings().mockMaker(MockMakers.INLINE);
		var target = mock(LivingEntity.class);
		var level = mock(ServerLevel.class);
		var source = new DamageSource(Holder.direct(new DamageType("soul_settlement_test", 0)));
		source.lobecorp$addLcDamageType(LcDamageType.THE_SOUL);
		var container = new DamageContainer(source, damage);
		var attributes = mock(AttributeMap.class);
		var soul = mock(AttributeInstance.class);
		var maxHealth = mock(AttributeInstance.class);
		var health = new AtomicReference<>(60F);
		var resources = new AtomicReference<>(new Balances(0, current, 0, maximum));
		var compensations = new ArrayList<Float>();
		when(target.level()).thenReturn(level);
		when(target.isAlive()).thenAnswer(call -> health.get() > 0);
		when(target.getHealth()).thenAnswer(call -> health.get());
		when(target.getAttributeValue(Attributes.MAX_HEALTH)).thenReturn(50D);
		when(target.getAttribute(Attributes.MAX_HEALTH)).thenReturn(maxHealth);
		when(target.getAttribute(LcAttributes.MAX_THE_SOUL)).thenReturn(soul);
		when(target.getAttributes()).thenReturn(attributes);
		when(attributes.hasAttribute(LcAttributes.MAX_THE_SOUL)).thenReturn(true);
		when(soul.getValue()).thenReturn((double) maximum);
		when(target.lobecorp$getDamageContainer()).thenReturn(container);
		when(target.hasData(LcAttachmentTypes.LC_RESOURCES)).thenReturn(true);
		when(target.getData(LcAttachmentTypes.LC_RESOURCES)).thenAnswer(call -> resources.get());
		when(target.getExistingDataOrNull(LcAttachmentTypes.LC_RESOURCES)).thenAnswer(call -> resources.get());
		when(target.getAttributeValue(LcAttributes.MAX_THE_SOUL)).thenReturn((double) maximum);
		var state = new CompoundTag();
		state.putString("soul_type", SoulTypes.FRACTURED_ECHO.getId().toString());
		state.putString("panic_type", PanicTypes.PANIC.getId().toString());
		state.putBoolean("soul_broken", true);
		when(target.getExistingDataOrNull(CombatAttachments.BREAK)).thenReturn(state);
		doAnswer(call -> {
			health.set(call.getArgument(0, Float.class));
			return null;
		}).when(target).setHealth(anyFloat());
		doAnswer(call -> {
			resources.set(call.getArgument(1, Balances.class));
			return null;
		}).when(target).setData(eq(LcAttachmentTypes.LC_RESOURCES), any(Balances.class));
		try (var armor = mockStatic(EgoArmorSuitUtil.class, settings);
		     var curios = mockStatic(EgoCurioUtil.class, settings);
		     var particles = mockStatic(DamageParticles.class, settings);
		     var flashes = mockStatic(DamageFlash.class, settings);
		     var weapons = mockStatic(EgoWeaponEventUtil.class, settings);
		     var continuous = mockStatic(ContinuousDamages.class, settings);
		     var dispatch = mockStatic(LcDamageUtil.class, withSettings().mockMaker(MockMakers.INLINE).defaultAnswer(call -> {
			     if (call.getMethod().getName().equals("applySoulCompensation")) {
				     compensations.add(call.getArgument(3, Float.class));
				     return null;
			     }
			     return call.callRealMethod();
		     }))) {
			curios.when(() -> EgoCurioUtil.resourceDamage(same(target), eq(LcDamageType.THE_SOUL), anyFloat()))
					.thenAnswer(call -> call.getArgument(2));
			continuous.when(() -> ContinuousDamages.report(target, DamageActions.HURT, "", 1)).thenAnswer(call -> {
				health.set(health.get() - nestedDamage);
				return null;
			});
			LcDamageUtil.incoming(new LivingIncomingDamageEvent(target, container));
			var context = LcDamageUtil.context(container);
			context.prepare(target, source, 0);
			assertEquals(0, LcDamageUtil.afterDamagePre(target, container, damage));
			assertEquals(current, resources.get().soul());
			context.settleSoul(target, source);
			context.settleSoul(target, source);
			if (resources.get().soul() < current || context.healthLoss() > 0) {
				flashes.verify(() -> DamageFlash.send(target, LcDamageType.THE_SOUL.filterMask()));
			}
			flashes.verifyNoMoreInteractions();
			return new Settlement(resources.get().soul(), health.get(), context.healthLoss(), compensations);
		}
	}

	private static class Settlement {
		private final float soul;
		private final float health;
		private final float capLoss;
		private final List<Float> compensation;

		private Settlement(float soul, float health, float capLoss, List<Float> compensation) {
			this.soul = soul;
			this.health = health;
			this.capLoss = capLoss;
			this.compensation = compensation;
		}
	}
}
