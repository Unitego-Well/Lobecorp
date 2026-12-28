package org.unitego.lobecorp.integration;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.lobecorp.registry.world.LcLevels;
import org.unitego.lobecorp.registry.world.item.FoodItems;
import org.unitego.containment.WarpAnchor;
import org.unitego.lobecorp.registry.world.item.WarpItems;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Tag("headless-game")
@EnabledIfEnvironmentVariable(named = "LOBE_BACKSTREETS_WORLD", matches = ".+")
class BackstreetsHostTest {
	@Test
	@Timeout(180)
	void fixedAnchorReturnsToDepartureWithoutChangingDestination() throws Exception {
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_BACKSTREETS_WORLD")))) {
			assertEquals("containment:warp_anchor", WarpItems.WARP_ANCHOR.getId().toString());
			assertEquals("containment:canned_enkephalin", FoodItems.CANNED_ENKEPHALIN.getId().toString());
			assertEquals("lobecorp:warp_anchor_backstreets_midnight", WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.getId().toString());
			var city = server.getLevel(LcLevels.MIDNIGHT_CLEANUP);
			assertNotNull(city);
			assertEquals("lobecorp:city/backstreets/midnight_cleanup", city.dimension().identifier().toString());
			var actor = server.createPlayer("BackstreetsTest");
			var origin = new Vec3(6.5, 200, 6.5);
			actor.setPos(origin);
			var anchor = WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.get();
			var stack = new ItemStack(anchor);
			actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
			assertEquals(InteractionResult.FAIL, anchor.use(actor.level(), actor, InteractionHand.MAIN_HAND));
			var fuel = new ItemStack(FoodItems.CANNED_ENKEPHALIN.get(), 2);
			actor.getInventory().setItem(2, fuel);

			for (var expected : List.of(city, server.overworld())) {
				assertEquals(InteractionResult.CONSUME, anchor.use(actor.level(), actor, InteractionHand.MAIN_HAND));
				anchor.finishUsingItem(stack, actor.level(), actor);
				actor.stopUsingItem();
				assertSame(expected, actor.level());
				var data = WarpAnchor.read(stack).orElseThrow();
				assertFalse(data.editable());
				assertEquals(LcLevels.MIDNIGHT_CLEANUP, data.anchor().orElseThrow().dimension());
				assertEquals(expected == city, data.returnPoint().isPresent());
				assertTrue(data.origin().isEmpty());
			}
			assertEquals(origin, actor.position());
			assertTrue(fuel.isEmpty());
		}
	}
}
