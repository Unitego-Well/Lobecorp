package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.Set;

public record PairedWeaponAnimation(LcAnimationDefinitionRef single, LcAnimationDefinitionRef paired) implements IWeaponAttackAnimation {
	@Override
	public LcAnimationDefinitionRef select(Player player, InteractionHand hand) {
		return partner(player, hand) == null ? single : paired;
	}

	@Override
	public @Nullable LcAnimationInstance play(Player player, InteractionHand hand, ItemStack source) {
		var other = partner(player, hand);
		if (other == null) {
			return LcServerAnimations.playHeld(player, single, hand, source);
		}

		var arm = LcHeldItemTrack.arm(player, hand);
		return LcServerAnimations.playHeld(player, paired,
				Set.of(LcHeldItemTrack.capture(arm, source), LcHeldItemTrack.capture(arm.getOpposite(), other)));
	}

	private @Nullable ItemStack partner(Player player, InteractionHand hand) {
		var otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		var other = player.getItemInHand(otherHand);
		return ItemHands.canUse(player, otherHand) && IEgoWeapon.provider(other.getItem()) instanceof IEgoWeapon weapon
				&& weapon.component(IWeaponAttackAnimation.class).filter(animation -> animation == this).isPresent()
				? other : null;
	}
}
