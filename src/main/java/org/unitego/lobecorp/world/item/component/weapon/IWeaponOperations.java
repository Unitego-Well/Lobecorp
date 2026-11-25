package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

public interface IWeaponOperations extends IWeaponComponent {
	@Nullable ItemOperationBinding binding(ItemOperation operation);

	boolean perform(EgoWeaponItem weapon, Player player, InteractionHand hand, ItemOperation operation,
	                ItemOperationPhase phase);
}
