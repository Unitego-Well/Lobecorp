package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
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
		if (!ItemHands.canUse(player, hand) || !canUse(player, player.getItemInHand(hand))) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide() && isCharged(player.getItemInHand(hand))) {
			EgoEquipmentUtil.beginCombat(player, this);
			ContinuousDamages.report(player, DamageActions.ATTACK, "", 1);
		}
		return super.use(level, player, hand);
	}

	@Override
	@NullMarked
	protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammunition,
	                                      boolean critical) {
		var projectile = super.createProjectile(level, shooter, weapon, ammunition, critical);
		if (projectile instanceof FireworkRocketEntity) {
			projectile.setData(LcAttachmentTypes.EGO_CROSSBOW_DAMAGE, HandAttackAttributeUtil.damage(shooter, InteractionHand.MAIN_HAND));
		}
		return projectile;
	}

	@Override
	@NullMarked
	protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float power, float uncertainty,
	                               float angle, @Nullable LivingEntity target) {
		if (projectile instanceof AbstractArrow arrow && power > 0) {
			arrow.setBaseDamage(HandAttackAttributeUtil.damage(shooter, InteractionHand.MAIN_HAND) / power);
		}
		super.shootProjectile(shooter, projectile, index, power, uncertainty, angle, target);
	}
}
