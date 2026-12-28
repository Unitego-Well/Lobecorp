package org.unitego.lobecorp.world.containment.data;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.events.ContainmentEvents;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacilityIdentityTest {
	@Test
	void integratedLedgerHasItsOwnStorageKey() {
		assertEquals("containment:integrated_facilities", FacilitySavedData.TYPE.id().toString());
	}

	@Test
	void onlyCurrentSpecimenBindingsSurviveReload() {
		var entity = mock(Entity.class);
		var data = new CompoundTag();
		when(entity.getPersistentData()).thenReturn(data);
		var retired = UUID.randomUUID();
		data.store("lobecorp_containment_live_specimen", UUIDUtil.CODEC, retired);
		assertTrue(ContainmentEvents.boundSpecimen(entity).isEmpty());
		var current = UUID.randomUUID();
		ContainmentEvents.bindLiving(entity, current);
		when(entity.getPersistentData()).thenReturn(data.copy());
		assertEquals(Optional.of(current), ContainmentEvents.boundSpecimen(entity));
		assertEquals(Optional.of(current), data.read("containment:specimen", UUIDUtil.CODEC));
		assertEquals(Optional.of(retired), data.read("lobecorp_containment_live_specimen", UUIDUtil.CODEC));
	}
}
