package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.item.ItemStack;
import org.unitego.egocurios.HealingTimers;
import top.theillusivec4.curios.api.SlotContext;

public final class PeriodicHealingComponent implements ICurioComponent {
	@Override
	public void tick(SlotContext context, ItemStack stack) {
		HealingTimers.tick(context, stack, false);
	}

	@Override
	public void unequip(SlotContext context, ItemStack stack) {
		HealingTimers.tick(context, stack, true);
	}
}
