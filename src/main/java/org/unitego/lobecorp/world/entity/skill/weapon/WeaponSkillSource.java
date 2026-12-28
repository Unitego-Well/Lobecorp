package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.UUID;

public record WeaponSkillSource(IEgoWeapon weapon, InteractionHand hand, ItemStack stack, UUID identity) {
	public WeaponSkillSource(IEgoWeapon weapon, InteractionHand hand, ItemStack stack) {
		this(weapon, hand, stack.has(LcDataComponents.WEAPON_SOURCE_ID) ? stack.copy() : stack,
				stack.get(LcDataComponents.WEAPON_SOURCE_ID));
	}

	public boolean valid(Player player) {
		var current = player.getItemInHand(hand);
		return player.isAlive() && ItemHands.canUse(player, hand) && current.getItem() == weapon.asItem() && !current.isEmpty()
				&& (identity != null ? identity.equals(current.get(LcDataComponents.WEAPON_SOURCE_ID))
				: current == stack) && weapon.canUse(player, current);
	}
}
