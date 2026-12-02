package org.unitego.lobecorp.world.containment.data;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
