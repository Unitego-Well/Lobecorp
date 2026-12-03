package org.unitego.lobecorp.world.containment.room;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FacilityOrdealsTest {
	@Test
	public void respectsSwitchThresholdAndKeepsFacilityOwnershipIsolated() {
		var data = new FacilitySavedData();
		var first = addFacility(data);
		var second = addFacility(data);
		var instances = Map.of(first, UUID.randomUUID(), second, UUID.randomUUID());
		Function<UUID, Optional<UUID>> starter = facility -> Optional.of(instances.get(facility));
		data.tickMeltdowns(20, 20, 10, 0);
		assertEquals(1, data.facility(first).orElseThrow().meltdownLevel());
		FacilityOrdeals.tryStart(data, true, 2, starter);
		assertTrue(data.facility(first).orElseThrow().activeOrdealId().isEmpty());
		data.tickMeltdowns(40, 20, 10, 0);
		FacilityOrdeals.tryStart(data, false, 2, starter);
		assertTrue(data.facility(first).orElseThrow().activeOrdealId().isEmpty());
		FacilityOrdeals.tryStart(data, true, 2, starter);
		assertEquals(Optional.of(instances.get(first)), data.facility(first).orElseThrow().activeOrdealId());
		assertEquals(Optional.of(instances.get(second)), data.facility(second).orElseThrow().activeOrdealId());

		data.clearOrdeal(instances.get(first));
		FacilityOrdeals.tryStart(data, true, 2, starter);
		assertTrue(data.facility(first).orElseThrow().activeOrdealId().isEmpty());
		data.settleShift(first);
		assertEquals(0, data.facility(first).orElseThrow().meltdownLevel());
		assertEquals(Optional.of(instances.get(second)), data.facility(second).orElseThrow().activeOrdealId());
	}

	private static UUID addFacility(FacilitySavedData data) {
		var id = UUID.randomUUID();
		ResourceKey<AbnormalityDefinition> species = ResourceKey.create(LcRegistrieKeys.ABNORMALITY,
				Identifier.withDefaultNamespace("ordeal_test"));
		data.createFacility(id, UUID.randomUUID());
		data.addSpecimen(id, UUID.randomUUID(), new SpecimenData(species, SpecimenState.CONTAINED, 8, 1,
				Optional.empty(), Optional.empty(), Optional.empty(), 0, 0, 0, 0));
		data.beginShift(id, 100, 0, 20);
		return id;
	}
}
