package org.unitego.lobecorp.world.containment.data;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.CatalogResearch;
import org.unitego.lobecorp.world.containment.room.FacilityStationBlockEntity;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FacilityResearchTest {
	@Test
	public void awardingPointsDoesNotUnlockOrSpendThem() {
		var stageId = Identifier.withDefaultNamespace("archive");
		var blueprint = Identifier.withDefaultNamespace("blueprint");
		var stage = new AbnormalityDefinition.ResearchStage(stageId, 5, Set.of(blueprint));
		var research = FacilityResearch.EMPTY.award(4);
		assertTrue(research.archiveStages().isEmpty());
		assertSame(research, research.unlock(stage));

		var funded = research.award(3);
		assertEquals(7, funded.points());
		assertTrue(funded.blueprints().isEmpty());

		var unlocked = funded.unlock(stage);
		assertEquals(2, unlocked.points());
		assertEquals(Set.of(stageId), unlocked.archiveStages());
		assertEquals(Set.of(blueprint), unlocked.blueprints());
		assertSame(unlocked, unlocked.unlock(stage));
	}

	@Test
	public void subsequentAwardsPreserveUnlockedContent() {
		var stage = new AbnormalityDefinition.ResearchStage(Identifier.withDefaultNamespace("archive"), 2, Set.of());
		var unlocked = FacilityResearch.EMPTY.award(2).unlock(stage);
		var awarded = unlocked.award(3);
		assertEquals(3, awarded.points());
		assertEquals(unlocked.archiveStages(), awarded.archiveStages());
		assertEquals(unlocked.blueprints(), awarded.blueprints());
	}

	@Test
	public void everyToolUnlocksBothStagesWithoutAddingEnergy() {
		var ledger = new FacilitySavedData();
		var facility = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		assertTrue(ledger.beginShift(facility, 20, 0, 100));
		int tools = 0;
		for (var entry : LcRegistries.ABNORMALITY.entrySet()) {
			var species = entry.getKey();
			var definition = entry.getValue();
			if (definition.toolBehavior().isEmpty()) {
				continue;
			}
			tools++;
			var stages = definition.researchStages();
			assertFalse(ledger.tryUnlockResearch(facility, species, stages.get(1).id()));
			assertTrue(ledger.tryUnlockResearch(facility, species, stages.getFirst().id()));
			assertFalse(ledger.tryUnlockResearch(facility, species, stages.get(1).id()));
			for (var stage : stages.subList(1, stages.size())) {
				assertTrue(ledger.recordToolObservation(facility, species, CatalogResearch.TOOL_OBSERVATION_LIMIT));
				assertTrue(ledger.tryUnlockResearch(facility, species, stage.id()));
			}
			assertFalse(ledger.recordToolObservation(facility, species, CatalogResearch.TOOL_OBSERVATION_LIMIT));
			assertEquals(0, ledger.facility(facility).orElseThrow().research(species).points());
		}
		assertEquals(17, tools);
		assertEquals(0, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
	}

	@Test
	@Tag("headless-game")
	public void catalogBlueprintUsesUnlockedSinglePieceAndConsumesPublishedCost(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var level = server.overworld();
			var player = server.createPlayer("Researcher");
			var bench = new BlockPos(8, -59, 8);
			player.setPos(8.5, -59, 9.5);
			level.setBlockAndUpdate(bench, LcBlocks.EGO_RESEARCH_BENCH.get().defaultBlockState());
			var ledger = FacilitySavedData.get(server);
			var facility = UUID.randomUUID();
			ledger.createFacility(facility, player.getUUID());
			assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(bench)).bind(facility);
			var species = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, CatalogTypes.id("training_rabbits"));
			var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
			var stages = definition.researchStages();
			var armor = stages.get(2).blueprints().stream().sorted().findFirst().orElseThrow();
			var blueprint = definition.blueprints().get(armor);
			assertTrue(ledger.beginShift(facility, 60, 0, 100));
			ledger.recordPositiveBoxes(facility, species, 60);
			assertFalse(ledger.tryUnlockResearch(facility, species, stages.get(2).id()));
			assertFalse(FacilityStations.research(player, bench, species, armor));
			for (var stage : stages.subList(0, 3)) {
				assertTrue(ledger.tryUnlockResearch(facility, species, stage.id()));
			}
			assertEquals(60, ledger.settleShift(facility));
			var ingredient = blueprint.ingredients().getFirst();
			player.getInventory().setItem(0, new ItemStack(ingredient.item(), ingredient.count() + 1));
			assertTrue(FacilityStations.research(player, bench, species, armor));
			assertEquals(1, player.getInventory().getItem(0).getCount());
			assertSame(blueprint.output(), player.getInventory().getItem(1).getItem());
			assertEquals(60 - blueprint.energyCost(), ledger.facility(facility).orElseThrow().settledEnergy());
		}
	}
}
