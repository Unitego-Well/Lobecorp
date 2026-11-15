package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

public class EgoCrossbowItem extends CrossbowItem implements IEgoWeapon, IItemOperations {
	private EgoWeaponDefinition equipment;

	public EgoCrossbowItem(Properties properties) {
		super(properties);
	}

	@Override
	public EgoWeaponDefinition equipment() {
		return equipment;
	}

	public void configure(EgoWeaponDefinition definition) {
		if (equipment != null) {
			throw new IllegalStateException("Weapon already configured");
		}
		equipment = definition;
	}

	@Override
	public ItemOperationBinding operation(ItemOperation operation, InteractionHand hand) {
		return null;
	}

	@Override
	public ItemOperationBinding operation(ItemStack stack, ItemOperation operation, InteractionHand hand) {
		return EgoWeaponItem.dynamicBinding(stack, operation, hand);
	}

	@Override
	public boolean onOperation(Player player, InteractionHand hand, ItemOperation operation,
	                           ItemOperationPhase phase, long heldTicks) {
		return Boolean.TRUE.equals(EgoWeaponItem.dynamicOperation(this, player, hand, operation, phase));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!canUse(player, player.getItemInHand(hand))) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide() && isCharged(player.getItemInHand(hand))) {
			EgoEquipmentUtil.beginCombat(player, this);
			ContinuousDamages.report(player, DamageActions.ATTACK, "", 1);
		}
		return super.use(level, player, hand);
	}
}
