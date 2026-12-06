package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandInIdentityTest {
	@Test
	void theSameStandInSupportsIndependentAppearancesWithoutBecomingAWildSpecies() {
		var enderman = definition("enderman", 1, true, Optional.empty());
		var slime = definition("slime", 1, false, Optional.of(new ToolBehavior(ToolBehavior.Mode.INSTANT, 0, null,
				new AbnormalityTrait() {})));
		assertEquals(enderman.entityType().orElseThrow().get(), slime.entityType().orElseThrow().get());
		assertEquals(Mob.class, StandInAbnormalityEntity.class.getSuperclass());
		assertTrue(LcAbnormalities.findByEntityType(enderman.entityType().orElseThrow().get()).isEmpty());
		assertTrue(LcAbnormalities.findByEntityType(EntityType.ENDERMAN).isEmpty());
		assertTrue(LcAbnormalities.findByEntityType(EntityType.SLIME).isEmpty());
		assertEquals(Identifier.withDefaultNamespace("enderman"), enderman.appearance().orElseThrow());
		assertEquals(Identifier.withDefaultNamespace("slime"), slime.appearance().orElseThrow());
		assertEquals(StandInAppearance.TALL_WALKER, enderman.publicAppearance());
		assertEquals(StandInAppearance.GEL_CUBE, slime.publicAppearance());
		assertTrue(enderman.canBreach());
		assertFalse(slime.canBreach());
		assertFalse(slime.wildEligible());
	}

	@Test
	void publicAppearanceDoesNotEncodeTheCatalogScale() {
		var small = definition("slime", .8F, true, Optional.empty());
		var large = definition("slime", 1.3F, true, Optional.empty());
		assertEquals(StandInAppearance.GEL_CUBE.key(), small.publicAppearance().key());
		assertEquals(small.publicAppearance().key(), large.publicAppearance().key());
		assertEquals(StandInAppearance.GENERIC,
				StandInAppearance.fromPublicKey(Identifier.withDefaultNamespace("slime")));
	}

	private static AbnormalityDefinition definition(String appearance, float scale, boolean breach,
	                                               Optional<ToolBehavior> tool) {
		return new AbnormalityDefinition(Optional.of(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY), DangerLevel.TETH,
				new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 10, 1, Map.of(), List.of(), false, Map.of(),
				Optional.of(Identifier.withDefaultNamespace(appearance)), scale, breach, List.of(), tool);
	}
}
