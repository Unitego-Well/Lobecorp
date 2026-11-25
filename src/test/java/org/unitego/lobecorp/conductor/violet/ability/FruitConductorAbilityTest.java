package org.unitego.lobecorp.conductor.violet.ability;

import net.minecraft.world.entity.Mob;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.conductor.ability.IConductorAbility.AbilityKind;
import org.unitego.lobecorp.conductor.ability.IConductorAbility.DamageKind;
import org.unitego.lobecorp.conductor.ability.IConductorAbility.Display;
import org.unitego.lobecorp.registry.conductor.ConductorAbilityRegistry;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.registry.world.entity.skill.VioletOrdealSkills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

public class FruitConductorAbilityTest {
	@Test
	public void fruitCardsRetainPerHitDamageAndMeleeUsesTheAttackAttribute() {
		var cards = ConductorAbilityRegistry.definitions(OrdealEntityTypes.FRUIT_OF_UNDERSTANDING.get());
		var mob = mock(Mob.class);
		assertEquals(new Display(DamageKind.DYNAMIC, 0, AbilityKind.BASIC),
				cards.get(VioletOrdealSkills.FRUIT_ATTACK.getId()).ability().display(mob));
		assertEquals(new Display(DamageKind.FIXED, 8, AbilityKind.ATTACK),
				cards.get(VioletOrdealSkills.FRUIT_BULLETS.getId()).ability().display(mob));
		assertEquals(new Display(DamageKind.FIXED, 30, AbilityKind.ATTACK),
				cards.get(VioletOrdealSkills.FRUIT_SELF_DESTRUCT.getId()).ability().display(mob));
	}
}
