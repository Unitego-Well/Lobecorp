package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public record PairedWeaponAnimation(LcAnimationDefinitionRef single, LcAnimationDefinitionRef paired) implements IWeaponAttackAnimation {
	@Override
	public LcAnimationDefinitionRef select(Player player, InteractionHand hand) {
		var otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		return player.getItemInHand(otherHand).getItem() instanceof IEgoWeapon weapon
				&& weapon.component(IWeaponAttackAnimation.class).filter(animation -> animation == this).isPresent()
				? paired : single;
	}
}
