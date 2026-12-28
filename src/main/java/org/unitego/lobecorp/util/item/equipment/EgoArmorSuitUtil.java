package org.unitego.lobecorp.util.item.equipment;

import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.egoequipment.api.SuitSlot;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

import java.util.Optional;

public class EgoArmorSuitUtil {
	public static boolean isPrimary(SlotContext context) {
		return SuitSlot.isPrimary(context);
	}

	public static boolean isCurrentPrimary(SlotContext context, ItemStack stack) {
		return SuitSlot.current(context, stack).isPresent();
	}

	public static Optional<SlotResult> equipped(LivingEntity wearer) {
		return SuitSlot.equipped(wearer).filter(result -> EgoArmorItems.suit(result.stack()) != null);
	}
}
