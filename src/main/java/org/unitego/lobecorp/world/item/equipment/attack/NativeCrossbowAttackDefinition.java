package org.unitego.lobecorp.world.item.equipment.attack;

import net.minecraft.sounds.SoundEvents;
import org.unitego.lobecorp.world.item.component.equipment.HitscanShotComponent;

public class NativeCrossbowAttackDefinition extends RangedAttackDefinition {
	public NativeCrossbowAttackDefinition(double range) {
		super(range, new HitscanShotComponent(false), HandPolicy.MAIN_HAND, false, () -> SoundEvents.CROSSBOW_SHOOT);
	}

}
