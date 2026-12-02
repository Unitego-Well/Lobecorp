package org.unitego.lobecorp.world.containment.room;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class FacilityDeliveryTest {
	private static Holder<Item> stick;
	private static Holder<Item> dirt;

	@BeforeAll
	public static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		var defaults = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build();
		stick = Holder.direct(Items.STICK, defaults);
		dirt = Holder.direct(Items.DIRT, defaults);
	}

	@Test
	public void mergesIdenticalComponentsInFullInventoryWithoutChangingInput() {
		var matching = new ItemStack(stick, 10);
		matching.set(DataComponents.CUSTOM_NAME, Component.literal("Output"));
		var output = matching.copyWithCount(1);
		var stacks = List.of(new ItemStack(dirt, 64), matching);

		var delivery = FacilityStations.planDelivery(stacks::get, stacks.size(), 64, Map.of(), output).orElseThrow();

		assertEquals(1, delivery.slot());
		assertEquals(11, delivery.stack().getCount());
		assertEquals(10, matching.getCount());
		assertEquals(1, output.getCount());
	}

	@Test
	public void checksRemainingCountAfterVirtualConsumption() {
		var stacks = List.of(new ItemStack(stick, 64));
		var output = new ItemStack(stick);

		assertFalse(FacilityStations.planDelivery(stacks::get, stacks.size(), 64, Map.of(), output).isPresent());
		var delivery = FacilityStations.planDelivery(stacks::get, stacks.size(), 64, Map.of(0, 2), output).orElseThrow();

		assertEquals(63, delivery.stack().getCount());
		assertEquals(64, stacks.getFirst().getCount());
	}

	@Test
	public void differentComponentsRequireAFreeSlot() {
		var stacks = List.of(new ItemStack(stick), new ItemStack(dirt, 12));
		var output = new ItemStack(stick);
		output.set(DataComponents.CUSTOM_NAME, Component.literal("Output"));

		assertFalse(FacilityStations.planDelivery(stacks::get, stacks.size(), 64, Map.of(), output).isPresent());
		var delivery = FacilityStations.planDelivery(stacks::get, stacks.size(), 64, Map.of(1, 12), output).orElseThrow();

		assertEquals(1, delivery.slot());
		assertEquals(1, delivery.stack().getCount());
		assertEquals(12, stacks.get(1).getCount());
	}
}
