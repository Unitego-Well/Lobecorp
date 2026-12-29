package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WeaponControlsTest {
	@Test
	void registeredOperationsRespectNativeWeapons() {
		int attacks = 0;
		int uses = 0;
		int melee = 0;
		int bows = 0;
		for (var binding : EgoWeaponItems.BINDINGS.values()) {
			boolean attack = binding.operation(ItemOperation.ATTACK, InteractionHand.MAIN_HAND) != null;
			boolean use = binding.operation(ItemOperation.USE, InteractionHand.MAIN_HAND) != null;
			if (binding.attackDefinition() instanceof NativeCrossbowAttackDefinition) {
				assertFalse(attack || use, binding.asItem().toString());
				bows++;
			}
			if (binding.attackDefinition() instanceof MeleeAttackDefinition) {
				assertFalse(attack || use, binding.asItem().toString());
				melee++;
			}
			attacks += attack ? 1 : 0;
			uses += use ? 1 : 0;
		}
		assertEquals(69, EgoWeaponItems.BINDINGS.size());
		assertEquals(24, attacks);
		assertEquals(6, uses);
		assertEquals(42, melee);
		assertEquals(3, bows);
	}
}
