package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("headless-game")
class WorkCuriosTest {
	@Test
	void conditionalWorkBonusesFollowTheEquippedCurioAndWorkTarget(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var player = server.createPlayer("CurioWorker");
			server.loadTickingChunk(BlockPos.ZERO);
			var bear = AbnormalityCatalogEntries.HAPPY_TEDDY_BEAR;
			var oneSin = AbnormalityCatalogEntries.ONE_SIN;
			var ordinary = species("training_rabbits");
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.BEAR_PAWS.get(), true);
			assertEquals(10, WorkCurios.success(player, WorkType.ATTACHMENT, bear));
			assertEquals(0, WorkCurios.success(player, WorkType.ATTACHMENT, ordinary));
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.BEAR_PAWS.get(), false);
			assertEquals(0, WorkCurios.success(player, WorkType.ATTACHMENT, bear));
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.PENITENCE.get(), true);
			assertEquals(10, WorkCurios.success(player, WorkType.ATTACHMENT, oneSin));
			assertEquals(0, WorkCurios.success(player, WorkType.ATTACHMENT, bear));
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.PENITENCE.get(), false);
			assertBonus(player, EgoCuriosItems.GRINDER_MK4.get(), WorkType.INSIGHT, 3, ordinary);
			assertBonus(player, EgoCuriosItems.JUSTITIA.get(), WorkType.REPRESSION, 6, ordinary);
			assertBonus(player, EgoCuriosItems.GOLD_RUSH.get(), WorkType.INSTINCT, 6, ordinary);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.SANGUINE_DESIRE.get(), true);
			player.getInventory().setItem(0, new ItemStack(EgoWeaponItems.SANGUINE_DESIRE.get()));
			assertEquals(-10, WorkCurios.speed(player));
			assertEquals(-10, WorkCurios.success(player, WorkType.ATTACHMENT, ordinary));
			player.getInventory().setItem(0, ItemStack.EMPTY);
			assertEquals(0, WorkCurios.speed(player));
			assertEquals(0, WorkCurios.success(player, WorkType.ATTACHMENT, ordinary));
		}
	}

	@Test
	void curioWorkAttributesStackOnceWithBaseTemperanceAndRespectDurationLimits(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var player = server.createPlayer("TemperanceWorker");
			server.loadTickingChunk(BlockPos.ZERO);
			var profile = new PlayerWorkerProfile(player);
			Virtues.setPoints(player, VirtueType.TEMPERANCE, 10);
			assertWorkAttributes(player, 5, 10);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.FAINT_AROMA.get(), true);
			assertWorkAttributes(player, 5, 12);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.COMPREHENSION_EYE.get(), true);
			assertWorkAttributes(player, 6, 14);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.FAINT_AROMA.get(), false);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.COMPREHENSION_EYE.get(), false);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.PLEASURE.get(), true);
			assertWorkAttributes(player, 2, 4);
			assertEquals(10, Virtues.basePoints(player, VirtueType.TEMPERANCE));
			player.getAttribute(LcAttributes.WORK_SPEED).setBaseValue(100);
			assertEquals(200, profile.duration());
			player.getAttribute(LcAttributes.WORK_SPEED).setBaseValue(-100);
			assertEquals(360, profile.duration());
		}
	}

	@Test
	void conditionalEffectsStackWithResearchNotesAndKeepWorkAttributesSeparate(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var player = server.createPlayer("LeaseWorker");
			server.loadTickingChunk(BlockPos.ZERO);
			var profile = new PlayerWorkerProfile(player);
			var species = species("training_rabbits");
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.GOLD_RUSH.get(), true);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.SANGUINE_DESIRE.get(), true);
			HeadlessTestServer.equipCurio(player, EgoCuriosItems.FAINT_AROMA.get(), true);
			player.getInventory().setItem(0, new ItemStack(EgoWeaponItems.SANGUINE_DESIRE.get()));
			assertWorkAttributes(player, 0, 2);

			try (var notes = EntityStateTags.retain(player, ToolBehavior.RESEARCH_NOTES_TAG)) {
				assertEquals(6, WorkCurios.success(player, WorkType.INSTINCT, species));
				assertEquals(0, WorkCurios.success(player, WorkType.INSIGHT, species));
				assertEquals(0, WorkCurios.speed(player));
				assertEquals(274, profile.duration());
				player.getInventory().setItem(0, ItemStack.EMPTY);
				assertEquals(16, WorkCurios.success(player, WorkType.INSTINCT, species));
				assertEquals(10, WorkCurios.speed(player));
				assertEquals(246, profile.duration());
			}

			assertEquals(6, WorkCurios.success(player, WorkType.INSTINCT, species));
			assertEquals(0, WorkCurios.speed(player));
			assertEquals(274, profile.duration());
		}
	}

	private static ResourceKey<AbnormalityDefinition> species(String name) {
		return ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(name));
	}

	private static void assertBonus(ServerPlayer player, EgoCurioItem curio,
	                               WorkType work, double bonus, ResourceKey<AbnormalityDefinition> species) {
		HeadlessTestServer.equipCurio(player, curio, true);
		assertEquals(bonus, WorkCurios.success(player, work, species));
		assertEquals(0, WorkCurios.success(player, WorkType.ATTACHMENT, species));
		HeadlessTestServer.equipCurio(player, curio, false);
		assertEquals(0, WorkCurios.success(player, work, species));
	}

	private static void assertWorkAttributes(ServerPlayer player, double success, double speed) {
		assertEquals(success, player.getAttributeValue(LcAttributes.WORK_SUCCESS_RATE));
		assertEquals(speed, player.getAttributeValue(LcAttributes.WORK_SPEED));
	}
}
