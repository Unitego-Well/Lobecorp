package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.entity.skill.SkillControls;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.weapon.AimedWeaponSkill;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponOperations;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationHint;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

import java.util.List;

public interface IntegratedWeaponOperations extends IEgoWeapon, IItemOperations {
	ItemOperationBinding SHOOT = new ItemOperationBinding(true, 0, 1, 0);

	@Override
	default ItemOperationBinding operation(ItemOperation operation, InteractionHand hand) {
		if (!attackDefinition().allows(hand)) {
			return null;
		}
		var controls = component(IWeaponOperations.class);
		if (controls.isPresent()) {
			return hand == InteractionHand.MAIN_HAND ? controls.get().binding(operation) : null;
		}

		if (equipment().aimSkill().get().logic() instanceof AimedWeaponSkill && operation == ItemOperation.ATTACK) {
			return ItemOperationBinding.CLICK;
		}
		if (equipment().triggers().containsKey(operation)) {
			return equipment().triggers().get(operation);
		}
		if (operation == ItemOperation.USE && (attackDefinition() instanceof SkillAttackDefinition
				|| attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming() && ranged.allows(hand))) {
			return ItemOperationBinding.CLICK;
		}
		if (operation != ItemOperation.ATTACK
				|| attackDefinition() instanceof NativeCrossbowAttackDefinition
				|| attackDefinition() instanceof MeleeAttackDefinition) {
			return null;
		}
		if (attackDefinition() instanceof RangedAttackDefinition ranged) {
			return ranged.allows(hand) ? SHOOT : null;
		}
		return hand == InteractionHand.MAIN_HAND
				? attackDefinition() instanceof SkillAttackDefinition ? ItemOperationBinding.COMBO : ItemOperationBinding.CLICK : null;
	}

	@Override
	default boolean repeatsOnHold(ItemOperation operation) {
		if (component(IWeaponOperations.class).isPresent()) {
			return false;
		}
		return operation != ItemOperation.USE || !(attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming());
	}

	@Override
	default boolean buffersRelease() {
		return component(IWeaponOperations.class).isPresent();
	}

	@Override
	default ItemOperationBinding operation(ItemStack stack, ItemOperation operation, InteractionHand hand) {
		var dynamic = EgoWeaponItem.dynamicBinding(stack, operation, hand);
		return dynamic == null ? operation(operation, hand) : dynamic;
	}

	@Override
	default List<ItemOperationHint> hints(Player player, InteractionHand hand) {
		if (equipment().aimSkill().get().logic() instanceof AimedWeaponSkill) {
			return List.of(
					new ItemOperationHint(ItemOperation.USE, ItemOperationPhase.PRESS,
							Component.translatable(WeaponHintTranslationKeys.AIM), true),
					new ItemOperationHint(ItemOperation.ATTACK, ItemOperationPhase.PRESS,
							Component.translatable(WeaponHintTranslationKeys.SHOOT), true, ItemOperation.USE, null));
		}

		return IItemOperations.super.hints(player, hand).stream().map(this::describeHint).toList();
	}

	private ItemOperationHint describeHint(ItemOperationHint hint) {
		var binding = equipment().triggeredSkills().get(new EgoWeaponItem.Trigger(hint.operation(), hint.phase()));
		if (binding != null) {
			return new ItemOperationHint(hint.operation(), hint.phase(), hint.label(), hint.available(), null, binding.skill().get());
		}

		if (attackDefinition() instanceof SkillAttackDefinition custom) {
			boolean attack = hint.operation() == ItemOperation.ATTACK;
			var skill = attack ? custom.normal() : custom.special();
			var label = Component.translatable(attack ? WeaponHintTranslationKeys.PRIMARY : WeaponHintTranslationKeys.SECONDARY);
			return new ItemOperationHint(hint.operation(), hint.phase(), label, hint.available(), null, skill);
		}

		if (hint.operation() == ItemOperation.USE && attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming()) {
			return new ItemOperationHint(hint.operation(), hint.phase(), Component.translatable(WeaponHintTranslationKeys.AIM), hint.available());
		}

		return hint;
	}

	@Override
	default boolean onOperation(Player player, InteractionHand hand,
	                           ItemOperation operation, ItemOperationPhase phase, long heldTicks) {
		if (phase != ItemOperationPhase.CANCEL && !ItemHands.canUse(player, hand)) {
			return false;
		}

		if (equipment().aimSkill().get().logic() instanceof AimedWeaponSkill aim) {
			if (!aim.acceptsInput(player, hand)) {
				return true;
			}
			if (operation == ItemOperation.ATTACK) {
				return phase != ItemOperationPhase.PRESS || WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM, aim.fireControl());
			}
			if (operation == ItemOperation.USE && (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL)) {
				player.stopUsingItem();
				return WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM, aim.lowerControl());
			}
		}
		var dynamic = EgoWeaponItem.dynamicOperation(this, player, hand, operation, phase);
		if (dynamic != null) {
			return dynamic;
		}
		var controls = component(IWeaponOperations.class);
		if (controls.isPresent()) {
			return controls.get().perform(this, player, hand, operation, phase);
		}
		var selected = equipment().triggeredSkills().get(new EgoWeaponItem.Trigger(operation, phase));
		if (selected != null) {
			return selected.control() == null
					? WeaponSkillUtil.cast(player, this, hand, selected.skill().get())
					: WeaponSkillUtil.control(player, this, hand, selected.skill().get(), selected.control());
		}
		if (equipment().triggers().containsKey(operation)) {
			return true;
		}
		return performStandardAction(player, hand, operation, phase);
	}

	private boolean performStandardAction(Player player, InteractionHand hand, ItemOperation operation, ItemOperationPhase phase) {
		if (operation == ItemOperation.USE) {
			if (attackDefinition() instanceof SkillAttackDefinition) {
				return phase != ItemOperationPhase.PRESS || WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.SECONDARY);
			}
			if (attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming()) {
				if (phase == ItemOperationPhase.PRESS) {
					player.startUsingItem(hand);
					if (!WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.AIM)) {
						player.stopUsingItem();
						return false;
					}
					return true;
				}
				if (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL) {
					player.stopUsingItem();
					WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM,
							SkillControls.CANCEL);
				}
				return true;
			}
		}
		if (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL) {
			return true;
		}
		if (attackDefinition() instanceof MeleeAttackDefinition) {
			return false;
		}
		if (!canUse(player, player.getItemInHand(hand))) {
			return false;
		}
		if (attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming() && player.isUsingItem()) {
			var state = player.getData(LcAttachmentTypes.WEAPON_USE);
			var charge = state.get(hand);
			if (charge.isEmpty() || !charge.get().ready(player.level().getGameTime())) {
				return false;
			}
		}
		return WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.PRIMARY);
	}
}
