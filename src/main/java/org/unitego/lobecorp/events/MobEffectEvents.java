package org.unitego.lobecorp.events;

import net.minecraft.world.InteractionHand;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.seedoflight.api.control.Stun;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.WeaponNativeAttack;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.level.CityDimensions;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class MobEffectEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onMobEffectAdded(MobEffectEvent.Added event) {
		LcShieldUtil.added(event);
		var effect = event.getEffectInstance();
		var target = event.getEntity();
		if (target.level().isClientSide() || !effect.getEffect().equals(LcMobEffects.STUN) || effect.getAmplifier() < 2) return;

		EntitySkillUtil.getCooldowns(target);
		if (!EntitySkillUtil.getActiveSkills(target).isEmpty()) {
			EntitySkillUtil.require(target).cancelAll(true);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onMobEffectRemoved(MobEffectEvent.Remove event) {
		if (!event.isCanceled()) {
			LcShieldUtil.removed(event.getEntity(), event.getEffect());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onMobEffectExpired(MobEffectEvent.Expired event) {
		MobEffectInstance effect = event.getEffectInstance();
		if (!event.isCanceled() && effect != null) {
			LcShieldUtil.removed(event.getEntity(), effect.getEffect());
		}
	}

	@SubscribeEvent
	public static void onAttackEntity(AttackEntityEvent event) {
		if (Stun.preventsActions(event.getEntity()) || ResourceBreakUtil.preventsCombat(event.getEntity())) {
			event.setCanceled(true);
		}

		var player = event.getEntity();
		var stack = player.getMainHandItem();
		if (!event.isCanceled() && !player.level().isClientSide() && stack.getItem() instanceof IEgoWeapon weapon) {
			if (!WeaponNativeAttack.active(player) && weapon instanceof IItemOperations operations
					&& operations.operation(stack, ItemOperation.ATTACK, InteractionHand.MAIN_HAND) != null) {
				event.setCanceled(true);
			} else if (!weapon.canUse(player, stack)) {
				event.setCanceled(true);
			} else {
				EgoWeaponUtil.beginCombat(player, weapon);
				if (!WeaponNativeAttack.active(player)) {
					MeleeControlUtil.startNativeSwing(player);
				}
			}
		}

		if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
			ContinuousDamages.report(event.getEntity(),
					DamageActions.ATTACK, "", 1);
		}
	}

	@SubscribeEvent
	public static void onItemUseStart(LivingEntityUseItemEvent.Start event) {
		if (ResourceBreakUtil.preventsCombat(event.getEntity()) && event.getItem().getItem() instanceof ProjectileWeaponItem) {
			event.setCanceled(true);
		}

		if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
			ContinuousDamages.report(event.getEntity(),
					DamageActions.ITEM_USE, "", 1);
			ContinuousDamages.report(event.getEntity(),
					DamageActions.ITEM, "", 1);
		}
	}

	@SubscribeEvent
	public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
		if (CityDimensions.isProtected(event.getLevel()) && event.getItemStack().getItem() instanceof BucketItem
				|| !ItemHands.canUse(event.getEntity(), event.getHand())) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
		}

		if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
			ContinuousDamages.report(event.getEntity(),
					DamageActions.ITEM_USE, "", 1);
			ContinuousDamages.report(event.getEntity(),
					DamageActions.ITEM, "", 1);
		}
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (CityDimensions.isProtected(event.getLevel()) && event.getItemStack().getItem() instanceof BucketItem
				|| !ItemHands.canUse(event.getEntity(), event.getHand())) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
		if (!ItemHands.canUse(event.getEntity(), event.getHand())) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
		if (!ItemHands.canUse(event.getEntity(), event.getHand())) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.ABORT
				&& !event.getEntity().isSpectator() && EgoWeaponUtil.attackReplacesMining(event.getEntity())) {
			event.setCanceled(true);
		}

		if (!event.isCanceled() && event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.ABORT
				&& !event.getEntity().level().isClientSide()) {
			ContinuousDamages.report(event.getEntity(),
					DamageActions.DIG, "", 1);
		}
	}

	@SubscribeEvent
	public static void onBreakBlock(BreakBlockEvent event) {
		if (CityDimensions.isProtected(event.getLevel())) {
			event.setCanceled(true);
		}
	}
}
