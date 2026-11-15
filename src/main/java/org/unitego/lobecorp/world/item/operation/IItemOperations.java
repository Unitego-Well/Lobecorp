package org.unitego.lobecorp.world.item.operation;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;

import java.util.ArrayList;
import java.util.List;

public interface IItemOperations {
	@Nullable ItemOperationBinding operation(ItemOperation operation, InteractionHand hand);

	default @Nullable ItemOperationBinding operation(net.minecraft.world.item.ItemStack stack,
	                                                 ItemOperation operation, InteractionHand hand) {
		return operation(operation, hand);
	}

	boolean onOperation(Player player, InteractionHand hand, ItemOperation operation,
	                    ItemOperationPhase phase, long heldTicks);

	default List<ItemOperationHint> hints(Player player, InteractionHand hand) {
		var result = new ArrayList<ItemOperationHint>();
		for (var operation : ItemOperation.values()) {
			var binding = operation(player.getItemInHand(hand), operation, hand);
			if (binding != null) {
				result.add(new ItemOperationHint(operation, binding.immediate() ? ItemOperationPhase.PRESS
						: ItemOperationPhase.SHORT_PRESS, Component.translatable(operation == ItemOperation.ATTACK
						? WeaponHintTranslationKeys.ATTACK : WeaponHintTranslationKeys.USE), true));
			}
		}
		return List.copyOf(result);
	}
}
