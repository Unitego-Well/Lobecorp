package org.unitego.lobecorp.events;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.world.horde.HordeParticipant;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HordeFadeDamageTest {
	@Test
	void untypedDamageIsStoppedBeforeSeedDispatchOnlyWhileFading() {
		for (ResourceKey<DamageType> type : List.of(DamageTypes.GENERIC_KILL, DamageTypes.FELL_OUT_OF_WORLD)) {
			DamageSource source = mock(DamageSource.class);
			when(source.is(type)).thenReturn(true);
			when(source.is(DamageTypeTags.BYPASSES_ARMOR)).thenReturn(true);
			when(source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)).thenReturn(true);
			assertNull(LcDamageType.resolve(source));
			assertTrue(canceledBeforeDispatch(source, 10));
			assertFalse(canceledBeforeDispatch(source, -1));
		}
	}

	@Test
	void ordinaryDamageRespectsFadeButSoulCompensationStillPasses() {
		DamageSource ordinary = mock(DamageSource.class);
		when(ordinary.is(DamageTypes.MOB_ATTACK)).thenReturn(true);
		assertTrue(canceledBeforeDispatch(ordinary, 10));
		assertFalse(canceledBeforeDispatch(ordinary, -1));

		DamageSource compensation = mock(DamageSource.class);
		when(compensation.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(true);
		assertFalse(canceledBeforeDispatch(compensation, 10));
	}

	private static boolean canceledBeforeDispatch(DamageSource source, long fadeAt) {
		LivingEntity member = mock(LivingEntity.class);
		when(member.hasData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(true);
		when(member.getData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(
				new HordeParticipant("event", "target", 0, fadeAt, 5));
		IEventBus bus = BusBuilder.builder().allowPerPhasePost().build();
		bus.register(LivingEntityEvents.class);
		LivingIncomingDamageEvent incoming = new LivingIncomingDamageEvent(member, new DamageContainer(source, 4));
		return bus.post(EventPriority.HIGHEST, incoming).isCanceled();
	}
}
