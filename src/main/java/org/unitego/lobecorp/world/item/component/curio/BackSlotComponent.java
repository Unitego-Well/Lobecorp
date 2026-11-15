package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

public record BackSlotComponent(Multiplicity multiplicity) implements ICurioComponent {
	@Override
	public boolean canEquip(SlotContext context, ItemStack stack) {
		if (multiplicity == Multiplicity.BILATERAL) {
			return true;
		}
		return CuriosApi.getCuriosInventory(context.entity()).map(inventory -> inventory.findCurios(stack.getItem()).stream()
				.noneMatch(result -> !result.slotContext().cosmetic()
						&& !result.slotContext().identifier().equals(context.identifier()))).orElse(false);
	}

	public enum Multiplicity {
		UNIQUE, BILATERAL
	}
}
