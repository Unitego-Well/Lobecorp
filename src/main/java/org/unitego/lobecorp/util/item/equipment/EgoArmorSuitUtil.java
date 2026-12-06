package org.unitego.lobecorp.util.item.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class EgoArmorSuitUtil {
	private static final int PRIMARY_INDEX = 0;

	public static boolean isPrimary(SlotContext context) {
		return EgoCurioSlots.SUIT_IDENTIFIER.equals(context.identifier())
				&& context.index() == PRIMARY_INDEX && !context.cosmetic();
	}

	private static Optional<ICurioStacksHandler> handler(LivingEntity wearer) {
		return CuriosApi.getCuriosInventory(wearer)
				.flatMap(inventory -> inventory.getStacksHandler(EgoCurioSlots.SUIT_IDENTIFIER));
	}

	private static ItemStack primaryStack(ICurioStacksHandler handler) {
		var stacks = handler.getStacks();
		return stacks.getSlots() > PRIMARY_INDEX ? stacks.getStackInSlot(PRIMARY_INDEX) : ItemStack.EMPTY;
	}

	public static boolean isCurrentPrimary(SlotContext context, ItemStack stack) {
		return isPrimary(context) && handler(context.entity()).map(EgoArmorSuitUtil::primaryStack).orElse(ItemStack.EMPTY) == stack;
	}

	public static Optional<SlotResult> equipped(LivingEntity wearer) {
		return handler(wearer).flatMap(handler -> {
			var stack = primaryStack(handler);
			var active = handler.getActiveStates();
			if (!(stack.getItem() instanceof EgoArmorSuitItem)
					|| (active.size() > PRIMARY_INDEX && !active.get(PRIMARY_INDEX))) {
				return Optional.empty();
			}

			var renders = handler.getRenders();
			boolean visible = renders.size() > PRIMARY_INDEX && renders.get(PRIMARY_INDEX);
			return Optional.of(new SlotResult(new SlotContext(EgoCurioSlots.SUIT_IDENTIFIER, wearer,
					PRIMARY_INDEX, false, visible), stack));
		});
	}

	public static @Nullable EgoArmorItem legacyArmor(LivingEntity wearer, EquipmentSlot slot) {
		return wearer.getItemBySlot(slot).getItem() instanceof EgoArmorItem armor && armor.armorType().getSlot() == slot
				? armor : null;
	}

	public static Set<Identifier> legacyResistanceModifiers(LivingEntity wearer) {
		var modifiers = new HashSet<Identifier>();
		for (var slot : EquipmentSlot.values()) {
			var armor = legacyArmor(wearer, slot);
			if (armor != null) {
				modifiers.add(EgoArmorItem.modifierId(armor.armorType()));
			}
		}
		return modifiers;
	}
}
